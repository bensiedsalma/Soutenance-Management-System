package Data;

import java.io.File;
import java.io.FileOutputStream;
import java.awt.Color;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.DefaultIndexedColorMap;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import les_classes.Affectation;
import les_classes.Professeur;
import les_classes.Soutenance;

public class ExcelExporter {

    public static void exporterAffectations(List<Affectation> affectations, File fichier) throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Affectations");
        CellStyle headerStyle = creerHeaderStyle(workbook);
        CellStyle texteStyle = creerCellStyle(workbook, new Color(242, 246, 252));

        Row header = sheet.createRow(0);
        String[] colonnes = {"CNE", "Etudiant", "Encadrant", "Filiere"};
        remplirLigne(header, colonnes, headerStyle);

        int rowIndex = 1;
        for (Affectation affectation : affectations) {
            Row row = sheet.createRow(rowIndex++);
            remplirCellule(row.createCell(0), affectation.getEtudiant().getcne(), texteStyle);
            remplirCellule(row.createCell(1), affectation.getEtudiant().getNomComplet(), texteStyle);
            remplirProfesseur(row.createCell(2), affectation.getEncadrant(), workbook);
            remplirCellule(row.createCell(3), affectation.getEtudiant().getFiliere(), texteStyle);
        }

        ajusterColonnes(sheet, colonnes.length);
        ecrire(workbook, fichier);
    }

    public static void exporterPlanning(List<Soutenance> planning, File fichier) throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Planning");
        CellStyle headerStyle = creerHeaderStyle(workbook);
        CellStyle texteStyle = creerCellStyle(workbook, new Color(242, 246, 252));
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

        Row header = sheet.createRow(0);
        String[] colonnes = {"Encadrant", "Jury membre 1", "Jury membre 2", "Date", "Heure", "Etudiant", "Filiere", "Salle"};
        remplirLigne(header, colonnes, headerStyle);

        int rowIndex = 1;
        for (Soutenance soutenance : planning) {
            Row row = sheet.createRow(rowIndex++);
            remplirProfesseur(row.createCell(0), soutenance.getEncadrant(), workbook);
            remplirProfesseur(row.createCell(1), professeurJury(soutenance, 0), workbook);
            remplirProfesseur(row.createCell(2), professeurJury(soutenance, 1), workbook);
            remplirCellule(row.createCell(3), soutenance.getDate().format(dateFormatter), texteStyle);
            remplirCellule(row.createCell(4), soutenance.getDate().format(timeFormatter),
                    couleurHeure(workbook, soutenance.getDate().format(timeFormatter)));
            remplirCellule(row.createCell(5), soutenance.getEtudiant().getNomComplet(), texteStyle);
            remplirCellule(row.createCell(6), soutenance.getEtudiant().getFiliere(), texteStyle);
            remplirCellule(row.createCell(7), soutenance.getSalle().toString(), texteStyle);
        }

        ajusterColonnes(sheet, colonnes.length);
        ecrire(workbook, fichier);
    }

    public static void exporterEmploi(List<Soutenance> emploi, List<Professeur> professeurs, File fichier) throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Emploi");
        CellStyle headerStyle = creerHeaderStyle(workbook);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

        Row header = sheet.createRow(0);
        String[] colonnes = {"Date", "Heure", "Etudiant", "Salle", "Professeur", "Role"};
        remplirLigne(header, colonnes, headerStyle);

        int rowIndex = 1;
        for (int i = 0; i < emploi.size(); i++) {
            Soutenance soutenance = emploi.get(i);
            Professeur professeur = professeurs == null || i >= professeurs.size() ? null : professeurs.get(i);
            Row row = sheet.createRow(rowIndex++);
            row.createCell(0).setCellValue(soutenance.getDate().format(dateFormatter));
            row.createCell(1).setCellValue(soutenance.getDate().format(timeFormatter));
            row.createCell(2).setCellValue(soutenance.getEtudiant().getNomComplet());
            row.createCell(3).setCellValue(soutenance.getSalle().toString());
            row.createCell(4).setCellValue(professeur == null ? juryText(soutenance.getJury()) : professeur.toString());
            row.createCell(5).setCellValue(roleText(soutenance, professeur));
        }

        ajusterColonnes(sheet, colonnes.length);
        ecrire(workbook, fichier);
    }

    private static String juryText(List<Professeur> jury) {
        StringBuilder text = new StringBuilder();
        for (Professeur professeur : jury) {
            if (text.length() > 0) {
                text.append(" | ");
            }
            text.append(professeur.toString());
        }
        return text.toString();
    }

    private static String roleText(Soutenance soutenance, Professeur professeur) {
        if (professeur != null) {
            if (soutenance.getEncadrant().equals(professeur)) {
                return "Encadrant";
            }
            return "Jury";
        }
        StringBuilder text = new StringBuilder("Encadrant: ");
        text.append(soutenance.getEncadrant().toString());
        text.append(" | Jury: ");
        boolean premierJury = true;
        for (Professeur p : soutenance.getJury()) {
            if (p.equals(soutenance.getEncadrant())) {
                continue;
            }
            if (!premierJury) {
                text.append(", ");
            }
            text.append(p.toString());
            premierJury = false;
        }
        return text.toString();
    }

    private static CellStyle creerHeaderStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        return style;
    }

    private static CellStyle creerCellStyle(Workbook workbook, Color couleur) {
        XSSFCellStyle style = (XSSFCellStyle) workbook.createCellStyle();
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setFillForegroundColor(new XSSFColor(couleur, new DefaultIndexedColorMap()));
        return style;
    }

    private static void remplirCellule(Cell cell, String valeur, CellStyle style) {
        cell.setCellValue(valeur == null ? "" : valeur);
        cell.setCellStyle(style);
    }

    private static void remplirProfesseur(Cell cell, Professeur professeur, Workbook workbook) {
        if (professeur == null) {
            cell.setCellValue("");
            return;
        }
        cell.setCellValue(professeur.toString());
        cell.setCellStyle(couleurProfesseur(workbook, professeur));
    }

    private static Professeur professeurJury(Soutenance soutenance, int index) {
        List<Professeur> jury = soutenance.getJury();
        if (jury == null || index < 0 || index >= jury.size()) {
            return null;
        }
        return jury.get(index);
    }

    private static CellStyle couleurProfesseur(Workbook workbook, Professeur professeur) {
        XSSFCellStyle style = (XSSFCellStyle) workbook.createCellStyle();
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setFillForegroundColor(new XSSFColor(couleurProfesseur(professeur), new DefaultIndexedColorMap()));
        return style;
    }

    private static Color couleurProfesseur(Professeur professeur) {
        Color[] couleursPdfReference = {
                new Color(189, 215, 238),
                new Color(255, 255, 0),
                new Color(146, 208, 80),
                new Color(198, 224, 180),
                new Color(198, 89, 17),
                new Color(0, 176, 80),
                new Color(172, 185, 202),
                new Color(255, 153, 255),
                new Color(112, 48, 160),
                new Color(153, 255, 153),
                new Color(255, 0, 102),
                new Color(255, 153, 153),
                new Color(255, 217, 101),
                new Color(204, 0, 153),
                new Color(0, 255, 0),
                new Color(102, 255, 255),
                new Color(252, 228, 214),
                new Color(0, 0, 255),
                new Color(244, 176, 132),
                new Color(68, 113, 196),
                new Color(221, 235, 247),
                new Color(108, 59, 22),
                new Color(0, 176, 240),
                new Color(255, 0, 0),
                new Color(255, 153, 0),
                new Color(128, 128, 0),
                new Color(204, 204, 0)
        };
        int id = professeur == null ? 0 : professeur.getId();
        return couleursPdfReference[Math.abs(id) % couleursPdfReference.length];
    }

    private static CellStyle couleurHeure(Workbook workbook, String heure) {
        return creerCellStyle(workbook, couleurHeure(heure));
    }

    private static Color couleurHeure(String heure) {
        Color[] couleursHeures = {
        		new Color(150, 180, 215),
        		new Color(160, 200, 155),
        		new Color(225, 200, 120),
        		new Color(220, 165, 145),
        		new Color(185, 150, 175),
        		new Color(165, 155, 205),
        		new Color(150, 185, 190),
        		new Color(205, 165, 165)
        };
        int hash = heure == null ? 0 : heure.hashCode();
        return couleursHeures[Math.abs(hash) % couleursHeures.length];
    }

    private static void remplirLigne(Row row, String[] valeurs, CellStyle style) {
        for (int i = 0; i < valeurs.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(valeurs[i]);
            cell.setCellStyle(style);
        }
    }

    private static void ajusterColonnes(Sheet sheet, int nombreColonnes) {
        for (int i = 0; i < nombreColonnes; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private static void ecrire(Workbook workbook, File fichier) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(fichier)) {
            workbook.write(fos);
        } finally {
            workbook.close();
        }
    }
}
