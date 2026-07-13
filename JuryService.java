package gui;

import javax.swing.*;

import gui.panels.AffectationPanel;
import gui.panels.DashboardPanel;
import gui.panels.EmploiProfPanel;
import gui.panels.PlanningPanel;
import gui.panels.VerificationPanel;
import les_classes.Affectation;
import les_classes.Etudiant;
import les_classes.Professeur;
import les_classes.Salle;
import les_classes.Soutenance;

import java.util.ArrayList;
import java.util.List;

public class DashboardFrame extends JFrame {

    public DashboardFrame(List<Etudiant> etudiants, List<Professeur> professeurs, List<Salle> salles,
                          List<Affectation> affectations, List<Soutenance> planning) {
        initialiser(etudiants, professeurs, salles, affectations, planning);
    }

    public DashboardFrame() {
        initialiser(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }

    private void initialiser(List<Etudiant> etudiants, List<Professeur> professeurs, List<Salle> salles,
                             List<Affectation> affectations, List<Soutenance> planning) {
        setTitle("Gestion des Soutenances PFE");
        setSize(1200,700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab(
                "Dashboard",
                new DashboardPanel(etudiants, professeurs, salles, affectations, planning)
        );
        tabs.addTab(
                "Affectations",new AffectationPanel(affectations)
        );

        tabs.addTab("Planning",new PlanningPanel(planning));
        tabs.addTab("Emploi Professeurs",new EmploiProfPanel(planning)
        );
        tabs.addTab("Verification", new VerificationPanel(etudiants, professeurs, salles, affectations, planning));

        add(tabs);
    }
    public static void main(String[] args) {

        DashboardFrame dashboard =
                new DashboardFrame();

        dashboard.setVisible(true);

    }
}
