package gui;

import javax.swing.*;
import Data.ExcelImporter;
import les_classes.Affectation;
import les_classes.Etudiant;
import les_classes.Professeur;
import les_classes.Salle;
import les_classes.Soutenance;
import services.AffectationService;
import services.ContrainteValidationService;
import services.PlanningService;

import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class ConfigurationFrame extends JFrame {

    private JTextField txtFichier;

    private JSpinner dateDebut;
    private JSpinner nombreJours;
    private JSpinner heureDebut;
    private JSpinner heureFin;

    private File fichierSelectionne;

    public ConfigurationFrame() {
        setTitle("Gestion des Soutenances PFE");
        setSize(800, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        JPanel panelPrincipal = new JPanel(new BorderLayout());
        JLabel titre = new JLabel(
                "Gestion des Soutenances PFE",
                SwingConstants.CENTER
        );
        titre.setFont(
                new Font("Arial", Font.BOLD, 24)
        );
        JLabel sousTitre = new JLabel(
                "Importer le fichier Excel et configurer les jours et heures des soutenances",
                SwingConstants.CENTER
        );
        sousTitre.setFont(
                new Font("Arial", Font.PLAIN, 16)
        );
        JPanel formPanel = new JPanel(
                new GridLayout(6, 3, 10, 15)
        );

        formPanel.setBorder(
                BorderFactory.createEmptyBorder(
                        20,
                        50,
                        20,
                        50
                )
        );
        formPanel.add(new JLabel("Fichier Excel :")
        );
        txtFichier = new JTextField();
        txtFichier.setEditable(false);

        JButton btnParcourir =
                new JButton("Parcourir");

        formPanel.add(txtFichier);
        formPanel.add(btnParcourir);

        // ======================
        // DATE DEBUT
        // ======================

        formPanel.add(
                new JLabel("Date debut :")
        );

        dateDebut = new JSpinner(
                new SpinnerDateModel()
        );

        JSpinner.DateEditor editorDate =
                new JSpinner.DateEditor(
                        dateDebut,
                        "dd/MM/yyyy"
                );

        dateDebut.setEditor(editorDate);

        formPanel.add(dateDebut);
        formPanel.add(new JLabel());

        // ======================
        // NOMBRE DE JOURS
        // ======================

        formPanel.add(
                new JLabel("Nombre de jours :")
        );

        nombreJours = new JSpinner(
                new SpinnerNumberModel(3, 1, 30, 1)
        );

        formPanel.add(nombreJours);
        formPanel.add(new JLabel());

        // ======================
        // HEURE DEBUT
        // ======================

        formPanel.add(
                new JLabel("Heure debut :")
        );

        heureDebut = new JSpinner(
                new SpinnerDateModel(creerDateHeure(8, 0), null, null, Calendar.HOUR_OF_DAY)
        );
        JSpinner.DateEditor editorHeureDebut =
                new JSpinner.DateEditor(
                        heureDebut,
                        "HH:mm"
                );

        heureDebut.setEditor(editorHeureDebut);

        formPanel.add(heureDebut);
        formPanel.add(new JLabel());

        // ======================
        // HEURE FIN
        // ======================

        formPanel.add(
                new JLabel("Heure fin :")
        );

        heureFin = new JSpinner(
                new SpinnerDateModel(creerDateHeure(18, 0), null, null, Calendar.HOUR_OF_DAY)
        );
        JSpinner.DateEditor editorHeureFin =
                new JSpinner.DateEditor(
                        heureFin,
                        "HH:mm"
                );

        heureFin.setEditor(editorHeureFin);

        formPanel.add(heureFin);
        formPanel.add(new JLabel());
        JButton btnGenerer = new JButton("Générer le Planning");
        formPanel.add(new JLabel());
        formPanel.add(btnGenerer);
        formPanel.add(new JLabel());
        btnParcourir.addActionListener(e -> {
            JFileChooser chooser =new JFileChooser();
            int resultat =chooser.showOpenDialog(this);
            if (resultat ==JFileChooser.APPROVE_OPTION) {

                fichierSelectionne =
                        chooser.getSelectedFile();

                txtFichier.setText(
                        fichierSelectionne
                                .getAbsolutePath()
                );
            }
        });
        btnGenerer.addActionListener(e -> {

            if (fichierSelectionne == null) {

                JOptionPane.showMessageDialog(
                        this,
                        "Veuillez sélectionner un fichier Excel."
                );

                return;
            }
            List<Etudiant> etudiants = ExcelImporter.lireEtudiants(fichierSelectionne.getAbsolutePath());
            List<Professeur> professeurs = ExcelImporter.lireProfesseurs(fichierSelectionne.getAbsolutePath());
            List<Salle> salles = ExcelImporter.lireSalles(fichierSelectionne.getAbsolutePath());

            if (etudiants.isEmpty() || professeurs.isEmpty() || salles.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Le fichier Excel doit contenir les feuilles Etudiants, profs et salles avec des donnees."
                );
                return;
            }

            int nbJours = (Integer) nombreJours.getValue();
            LocalDate debut = toLocalDate((Date) dateDebut.getValue());
            LocalTime debutHeure = toLocalTime((Date) heureDebut.getValue());
            LocalTime finHeure = toLocalTime((Date) heureFin.getValue());

            if (debutHeure.isAfter(finHeure)) {
                JOptionPane.showMessageDialog(
                        this,
                        "L'heure debut doit etre avant l'heure fin."
                );
                return;
            }

            List<LocalDate> dates = creerDates(debut, nbJours);
            List<LocalTime> heures = creerHeures(debutHeure, finHeure);

            AffectationService affectationService = new AffectationService();
            affectationService.genererAffectation(etudiants, professeurs);
            List<Affectation> affectations = affectationService.getAffectations();

            PlanningService planningService = new PlanningService();
            List<Soutenance> planning = planningService.genererPlanningDepuisAffectations(affectations, professeurs, salles, dates, heures);

            ContrainteValidationService validationService = new ContrainteValidationService();
            List<String> contraintesNonVerifiees = validationService.verifierContraintes(
                    etudiants, professeurs, salles, affectations, planning
            );

            if (!contraintesNonVerifiees.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Le planning n'a pas ete genere car des contraintes ne sont pas verifiees :\n\n"
                                + messageContraintes(contraintesNonVerifiees),
                        "Contraintes non verifiees",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            DashboardFrame dashboard =
                    new DashboardFrame(etudiants, professeurs, salles, affectations, planning);

            dashboard.setVisible(true);

            dispose();

            JOptionPane.showMessageDialog(
                    dashboard,
                    "Fichier : "
                            + fichierSelectionne.getName()
                            + "\nDate debut : " + debut
                            + "\nNombre de jours : " + nbJours
                            + "\nHeure debut : " + debutHeure
                            + "\nHeure fin : " + finHeure
                            + "\nEtudiants importes : " + etudiants.size()
                            + "\nProfesseurs importes : " + professeurs.size()
                            + "\nSalles importees : " + salles.size()
                            + "\nAffectations : " + affectations.size()
                            + "\nSoutenances planifiees : " + planning.size()
            );

            // ======================
            // ETAPES SUIVANTES
            // ======================

            // ExcelService
            // AffectationAlgorithm
            // PlanningAlgorithm
            // ValidationService

            // DashboardFrame dashboard =
            //         new DashboardFrame();
            //
            // dashboard.setVisible(true);
            //
            // dispose();
        });

    

        JPanel centerPanel =
                new JPanel(
                        new BorderLayout()
                );
        centerPanel.add(
                sousTitre,BorderLayout.NORTH
        );
        centerPanel.add(formPanel,BorderLayout.CENTER);
        panelPrincipal.add( titre,BorderLayout.NORTH);
        panelPrincipal.add( centerPanel, BorderLayout.CENTER
        );
        add(panelPrincipal);
    }

    private LocalDate toLocalDate(Date date) {
        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    private LocalTime toLocalTime(Date date) {
        return date.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalTime()
                .withSecond(0)
                .withNano(0);
    }

    private Date creerDateHeure(int heure, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, heure);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    private List<LocalDate> creerDates(LocalDate dateDebut, int nbJours) {
        List<LocalDate> dates = new ArrayList<>();
        for (int i = 0; i < nbJours; i++) {
            dates.add(dateDebut.plusDays(i));
        }
        return dates;
    }

    private List<LocalTime> creerHeures(LocalTime debut, LocalTime fin) {
        List<LocalTime> heures = new ArrayList<>();
        LocalTime heure = debut;
        while (!heure.isAfter(fin)) {
            heures.add(heure);
            heure = heure.plusHours(1);
        }
        return heures;
    }

    private String messageContraintes(List<String> contraintes) {
        StringBuilder message = new StringBuilder();
        int limite = Math.min(10, contraintes.size());
        for (int i = 0; i < limite; i++) {
            message.append("- ").append(contraintes.get(i)).append("\n");
        }
        if (contraintes.size() > limite) {
            message.append("- +").append(contraintes.size() - limite).append(" autre(s) contrainte(s).");
        }
        return message.toString();
    }

    public static void main(String[] args) {

        ConfigurationFrame frame =
                new ConfigurationFrame();

        frame.setVisible(true);
    }
}
