package gui.panels;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.filechooser.FileNameExtensionFilter;

import Data.ExcelExporter;
import Data.PdfExporter;
import les_classes.Affectation;

import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class AffectationPanel extends JPanel {

    private JTable table;
    private DefaultTableModel model;
    private List<Affectation> affectations;

    public AffectationPanel() {
        this(new ArrayList<>());
    }

    public AffectationPanel(List<Affectation> affectations) {
        this.affectations = affectations;
        setLayout(new BorderLayout());

        String[] colonnes = {
                "CNE",
                "Etudiant",
                "Encadrant",
                "Filiere"
        };
        model = new DefaultTableModel(colonnes, 0);
        table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bas = new JPanel();
        JButton exporterExcel = new JButton("Exporter Excel");
        exporterExcel.addActionListener(e -> exporterAffectationsExcel());
        bas.add(exporterExcel);
        JButton exporterPdf = new JButton("Exporter PDF");
        exporterPdf.addActionListener(e -> exporterAffectationsPdf());
        bas.add(exporterPdf);
        add(bas, BorderLayout.SOUTH);

        chargerAffectations(affectations);
    }

    public void chargerAffectations(List<Affectation> affectations) {
        this.affectations = affectations;
        model.setRowCount(0);
        if (affectations == null) {
            return;
        }
        for (Affectation a : affectations) {
            model.addRow(new Object[] {
                    a.getEtudiant().getcne(),
                    a.getEtudiant().getNomComplet(),
                    a.getEncadrant().toString(),
                    a.getEtudiant().getFiliere()
            });
        }
    }

    private void exporterAffectationsExcel() {
        if (affectations == null || affectations.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucune affectation a exporter.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Excel (*.xlsx)", "xlsx"));
        chooser.setSelectedFile(new File("affectations.xlsx"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                ExcelExporter.exporterAffectations(affectations, fichierAvecExtension(chooser.getSelectedFile(), ".xlsx"));
                JOptionPane.showMessageDialog(this, "Affectations Excel exportees avec succes.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erreur export Excel : " + ex.getMessage());
            }
        }
    }

    private void exporterAffectationsPdf() {
        if (affectations == null || affectations.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucune affectation a exporter.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("PDF (*.pdf)", "pdf"));
        chooser.setSelectedFile(new File("affectations.pdf"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                PdfExporter.exporterAffectations(affectations, fichierAvecExtension(chooser.getSelectedFile(), ".pdf"));
                JOptionPane.showMessageDialog(this, "Affectations PDF exportees avec succes.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erreur export PDF : " + ex.getMessage());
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

    public DefaultTableModel getModel() {
        return model;
    }

    public void setModel(DefaultTableModel model) {
        this.model = model;
    }
}
