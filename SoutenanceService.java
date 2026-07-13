package gui.panels;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import Data.ExcelExporter;
import Data.PdfExporter;
import les_classes.Professeur;
import les_classes.Soutenance;

public class EmploiProfPanel extends JPanel {
    private List<Soutenance> soutenances;
    private List<Soutenance> resultatRecherche;
    private List<Professeur> professeursRecherche;
    private JTable table;
    private JLabel titre;
    private String professeurSelectionne;

    public EmploiProfPanel(List<Soutenance> soutenances) {
        this.soutenances = soutenances == null ? new ArrayList<>() : soutenances;
        this.resultatRecherche = new ArrayList<>(this.soutenances);
        this.professeursRecherche = new ArrayList<>();
        setLayout(new BorderLayout());

        JPanel haut = new JPanel(new BorderLayout());
        JPanel recherchePanel = new JPanel();
        JTextField recherche = new JTextField(20);
        JButton btnRecherche = new JButton("Rechercher");
        JButton btnExporter = new JButton("Exporter Emploi");
        recherchePanel.add(new JLabel("Professeur : "));
        recherchePanel.add(recherche);
        recherchePanel.add(btnRecherche);
        recherchePanel.add(btnExporter);

        titre = new JLabel("Tous les emplois", SwingConstants.CENTER);
        titre.setFont(new Font("Arial", Font.BOLD, 16));
        haut.add(recherchePanel, BorderLayout.NORTH);
        haut.add(titre, BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);

        table = new JTable(new DefaultTableModel(new String[] {
                "Date", "Heure", "Etudiant", "Salle", "Professeur", "Role"
        }, 0));
        add(new JScrollPane(table), BorderLayout.CENTER);

        btnRecherche.addActionListener(e -> chargerEmploi(recherche.getText()));
        btnExporter.addActionListener(e -> exporterEmploi());
        chargerEmploi("");
    }

    private void chargerEmploi(String texteRecherche) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        resultatRecherche = new ArrayList<>();
        professeursRecherche = new ArrayList<>();
        professeurSelectionne = null;

        String recherche = texteRecherche == null ? "" : texteRecherche.toLowerCase().trim();
        for (Soutenance s : soutenances) {
            List<Professeur> professeurs = professeursConcernes(s, recherche);
            for (Professeur professeur : professeurs) {
                if (professeurSelectionne == null && professeur != null) {
                    professeurSelectionne = professeur.toString();
                }
                resultatRecherche.add(s);
                professeursRecherche.add(professeur);
                model.addRow(new Object[] {
                        s.getDate().toLocalDate(),
                        s.getDate().toLocalTime(),
                        s.getEtudiant().getNomComplet(),
                        s.getSalle(),
                        professeur,
                        roleProfesseur(s, professeur)
                });
            }
        }

        if (recherche.isEmpty()) {
            titre.setText("Tous les emplois");
        } else if (professeurSelectionne == null) {
            titre.setText("Aucun emploi trouve pour : " + texteRecherche);
        } else {
            titre.setText("Emploi de : " + professeurSelectionne);
        }
    }

    private Professeur trouverProfesseur(Soutenance soutenance, String recherche) {
        if (recherche == null || recherche.isEmpty()) {
            return null;
        }
        if (correspond(soutenance.getEncadrant(), recherche)) {
            return soutenance.getEncadrant();
        }
        for (Professeur professeur : soutenance.getJury()) {
            if (correspond(professeur, recherche)) {
                return professeur;
            }
        }
        return null;
    }

    private boolean correspond(Professeur professeur, String recherche) {
        String nom = professeur.getNom() == null ? "" : professeur.getNom().toLowerCase();
        String prenom = professeur.getPrenom() == null ? "" : professeur.getPrenom().toLowerCase();
        String nomComplet = professeur.toString().toLowerCase();
        return nom.contains(recherche) || prenom.contains(recherche) || nomComplet.contains(recherche);
    }

    private List<Professeur> professeursConcernes(Soutenance soutenance, String recherche) {
        List<Professeur> professeurs = new ArrayList<>();
        if (recherche == null || recherche.isEmpty()) {
            professeurs.add(soutenance.getEncadrant());
            for (Professeur professeur : soutenance.getJury()) {
                if (!professeur.equals(soutenance.getEncadrant())) {
                    professeurs.add(professeur);
                }
            }
            return professeurs;
        }
        Professeur professeur = trouverProfesseur(soutenance, recherche);
        if (professeur != null) {
            professeurs.add(professeur);
        }
        return professeurs;
    }

    private String roleProfesseur(Soutenance soutenance, Professeur professeur) {
        if (professeur == null) {
            return rolesSoutenance(soutenance);
        }
        if (soutenance.getEncadrant().equals(professeur)) {
            return "Encadrant";
        }
        return "Jury";
    }

    private String rolesSoutenance(Soutenance soutenance) {
        StringBuilder text = new StringBuilder("Encadrant: ");
        text.append(soutenance.getEncadrant().toString());
        text.append(" | Jury: ");
        boolean premierJury = true;
        for (Professeur professeur : soutenance.getJury()) {
            if (professeur.equals(soutenance.getEncadrant())) {
                continue;
            }
            if (!premierJury) {
                text.append(", ");
            }
            text.append(professeur.toString());
            premierJury = false;
        }
        return text.toString();
    }

    private void exporterEmploi() {
        if (resultatRecherche == null || resultatRecherche.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucun emploi a exporter.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        String nomFichier = professeurSelectionne == null ? "emploi_prof.xlsx"
                : "emploi_" + professeurSelectionne.replace(" ", "_") + ".xlsx";
        FileNameExtensionFilter excelFilter = new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx");
        FileNameExtensionFilter pdfFilter = new FileNameExtensionFilter("PDF (*.pdf)", "pdf");
        chooser.addChoosableFileFilter(excelFilter);
        chooser.addChoosableFileFilter(pdfFilter);
        chooser.setFileFilter(excelFilter);
        chooser.setSelectedFile(new File(nomFichier));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                if (estPdf(chooser, pdfFilter)) {
                    PdfExporter.exporterEmploi(resultatRecherche, professeursRecherche,
                            fichierAvecExtension(chooser.getSelectedFile(), ".pdf"));
                } else {
                    ExcelExporter.exporterEmploi(resultatRecherche, professeursRecherche,
                            fichierAvecExtension(chooser.getSelectedFile(), ".xlsx"));
                }
                JOptionPane.showMessageDialog(this, "Emploi exporte avec succes.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erreur export emploi : " + ex.getMessage());
            }
        }
    }

    private File fichierAvecExtension(File fichier, String extension) {
        String nom = fichier.getName();
        String nomLower = nom.toLowerCase();
        if (nomLower.endsWith(extension)) {
            return fichier;
        }
        nom = nom.replaceAll("(?i)\\.(xlsx|pdf|docx)$", "");
        return new File(fichier.getParentFile(), nom + extension);
    }

    private boolean estPdf(JFileChooser chooser, FileNameExtensionFilter pdfFilter) {
        return chooser.getFileFilter() == pdfFilter
                || chooser.getSelectedFile().getName().toLowerCase().endsWith(".pdf");
    }

    public List<Soutenance> getSoutenances() {
        return soutenances;
    }

    public void setSoutenances(List<Soutenance> soutenances) {
        this.soutenances = soutenances == null ? new ArrayList<>() : soutenances;
        chargerEmploi("");
    }
}
