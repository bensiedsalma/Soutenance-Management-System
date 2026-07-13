package Data;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.*;

import les_classes.Etudiant;
import les_classes.Professeur;
import les_classes.Salle;
public class ExcelImporter {

    private static String cellText(Row row, int index) {
        Cell cell = row.getCell(index, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
        DataFormatter formatter = new DataFormatter();
        return formatter.formatCellValue(cell).trim();
    }

    private static Sheet getSheet(Workbook workbook, String... names) {
        for (String name : names) {
            Sheet sheet = workbook.getSheet(name);
            if (sheet != null) {
                return sheet;
            }
        }
        return null;
    }

    public static List<Etudiant> lireEtudiants(String chemin) {

        List<Etudiant> etudiants = new ArrayList<>();

        try {
            FileInputStream fis =new FileInputStream(new File(chemin));
            Workbook workbook = WorkbookFactory.create(fis);
            Sheet sheet = getSheet(workbook, "Etudiants", "etudiants", "Etudiant", "Students");
            if (sheet == null) {
                workbook.close();
                return etudiants;
            }
            for(int i=1;i<=sheet.getLastRowNum();i++) {

                Row row = sheet.getRow(i);

                if(row == null)
                    continue;

                String cne = cellText(row, 0);
                String nom = cellText(row, 1);
                String prenom = cellText(row, 2);
                String emailPerso = cellText(row, 3);
                String emailAcad = cellText(row, 4);
                String filiere = cellText(row, 5);
                String langue = cellText(row, 6);
                if (cne.isEmpty() && nom.isEmpty() && prenom.isEmpty()) {
                    continue;
                }
                Etudiant e =
                        new Etudiant(
                                cne,
                                nom,
                                prenom,
                                emailPerso,
                                emailAcad,
                                filiere,
                                langue
                        );

                etudiants.add(e);
            }

            workbook.close();

        } catch(Exception e) {
            e.printStackTrace();
        }

        return etudiants;
}
    public static List<Professeur> lireProfesseurs(String chemin) {
        List<Professeur> profs = new ArrayList<>();
        try {
            FileInputStream fis =new FileInputStream(new File(chemin));
            Workbook workbook =WorkbookFactory.create(fis);
            Sheet sheet = getSheet(workbook, "profs", "Profs", "Professeurs", "professeurs");
            if (sheet == null) {
                workbook.close();
                return profs;
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (row == null)
                    continue;

                String idText = cellText(row, 0).replace(".0", "");
                String nom = cellText(row, 1);
                String prenom = cellText(row, 2);
                String discipline = cellText(row, 3);
                if (idText.isEmpty() || !idText.matches("\\d+")) {
                    continue;
                }
                int id = Integer.parseInt(idText);

                profs.add(
                        new Professeur(
                                id,
                                nom,
                                prenom,
                                discipline
                        )
                );
            }

            workbook.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return profs;
    }
    public static List<Salle> lireSalles(String chemin) {

        List<Salle> salles = new ArrayList<>();

        try {

            FileInputStream fis =
                    new FileInputStream(new File(chemin));

            Workbook workbook =
                    WorkbookFactory.create(fis);

            Sheet sheet = getSheet(workbook, "salles", "Salles", "Salle");
            if (sheet == null) {
                workbook.close();
                return salles;
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (row == null)
                    continue;

                String idText = cellText(row, 0).replace(".0", "");
                String nom = cellText(row, 1);
                if (idText.isEmpty() || !idText.matches("\\d+")) {
                    continue;
                }
                int id = Integer.parseInt(idText);

                salles.add(
                        new Salle(
                                id,
                                nom
                        )
                );
            }

            workbook.close();

        } catch (Exception e) {
            e.printStackTrace();
        }

        return salles;
    }
    }
