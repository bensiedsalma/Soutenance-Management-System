package Data;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

import les_classes.Professeur;
import les_classes.Soutenance;

public class PvDocxExporter {
    public static final String TEMPLATE_PATH =
            "C:\\Users\\po\\Documents\\S2\\Java\\projet java\\Fiche_Evaluation_PFE_NomEtudiant_Pre\u0301nom.docx";

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern POINTILLES = Pattern.compile("[.\\u2026]{3,}");

    public static void exporterPv(Soutenance soutenance, File fichier) throws Exception {
        try (FileInputStream fis = new FileInputStream(TEMPLATE_PATH);
                XWPFDocument document = new XWPFDocument(fis)) {

            remplacerDansDocument(document, soutenance);

            try (FileOutputStream fos = new FileOutputStream(fichier)) {
                document.write(fos);
            }
        }
    }

    private static void remplacerDansDocument(XWPFDocument document, Soutenance soutenance) {
        List<XWPFParagraph> tousLesParagraphes = new ArrayList<>();
        for (IBodyElement element : document.getBodyElements()) {
            if (element instanceof XWPFParagraph) {
                tousLesParagraphes.add((XWPFParagraph) element);
            } else if (element instanceof XWPFTable) {
                ajouterParagraphesTable((XWPFTable) element, tousLesParagraphes);
            }
        }
        remplacerDansParagraphes(tousLesParagraphes, soutenance);
    }

    private static void ajouterParagraphesTable(XWPFTable table, List<XWPFParagraph> paragraphes) {
        for (XWPFTableRow row : table.getRows()) {
            for (XWPFTableCell cell : row.getTableCells()) {
                paragraphes.addAll(cell.getParagraphs());
                for (XWPFTable tableInterne : cell.getTables()) {
                    ajouterParagraphesTable(tableInterne, paragraphes);
                }
            }
        }
    }

    private static void remplacerDansParagraphes(List<XWPFParagraph> paragraphes, Soutenance soutenance) {
        for (int i = 0; i < paragraphes.size(); i++) {
            XWPFParagraph paragraph = paragraphes.get(i);
            String texte = paragraph.getText();
            if (texte == null || texte.isEmpty()) {
                continue;
            }

            String normalized = normaliser(texte);
            if (normalized.contains("nom - prenom de l'eleve ingenieur")) {
                remplacerValeur(paragraphes, i, soutenance.getEtudiant().getNomComplet());
            } else if (normalized.startsWith("filiere")) {
                definirTexte(paragraph, "Filiere : " + valeur(soutenance.getEtudiant().getFiliere()));
            } else if (normalized.contains("intitule du rapport")) {
                remplacerValeur(paragraphes, i, valeur(soutenance.getEtudiant().getsujetpfe()));
            } else if (normalized.contains("signature des membres du jury")) {
                remplacerSignatures(paragraphes, i, soutenance);
            } else if (normalized.contains("l'encadrant")
                    || normalized.contains("encadrant (e) interne")
                    || normalized.contains("encadre par")) {
                remplacerValeur(paragraphes, i, soutenance.getEncadrant().toString());
            } else if (normalized.contains("membres du jury")) {
                remplacerJury(paragraphes, i, soutenance);
            } else if (normalized.startsWith("le :") || normalized.startsWith("le:")
                    || normalized.contains(" le :") || normalized.contains(" le:")) {
                remplacerDerniersPointilles(paragraph, soutenance.getDate().format(DATE_FORMATTER));
            }
        }
    }

    public static String nomFichier(Soutenance soutenance) {
        return "PV_" + nettoyerNomFichier(soutenance.getEtudiant().getNomComplet()) + ".docx";
    }

    public static String juryText(List<Professeur> jury) {
        StringBuilder text = new StringBuilder();
        for (Professeur professeur : jury) {
            if (text.length() > 0) {
                text.append(" | ");
            }
            text.append(professeur);
        }
        return text.toString();
    }

    private static void remplacerJury(List<XWPFParagraph> paragraphes, int indexMembresJury, Soutenance soutenance) {
        List<String> juryPv = membresJuryPv(soutenance);
        XWPFParagraph paragraph = paragraphes.get(indexMembresJury);
        if (contientPointilles(paragraph.getText())) {
            remplacerPointillesMultiples(paragraph, juryPv);
            return;
        }

        int indexJury = 0;
        for (int i = indexMembresJury + 1; i < paragraphes.size() && indexJury < juryPv.size(); i++) {
            XWPFParagraph candidat = paragraphes.get(i);
            String texte = candidat.getText();
            String normalized = normaliser(texte);
            if (normalized.contains("note du contenu") || normalized.startsWith("le :")
                    || normalized.contains("signature des membres du jury")) {
                break;
            }
            if (contientPointilles(texte)) {
                remplacerPointilles(candidat, texteOuVide(juryPv, indexJury));
                indexJury++;
            }
        }
    }

    private static List<String> membresJuryPv(Soutenance soutenance) {
        List<String> membres = new ArrayList<>();
        if (soutenance.getEncadrant() != null) {
            membres.add(soutenance.getEncadrant().toString());
        }
        if (soutenance.getJury() != null) {
            for (Professeur professeur : soutenance.getJury()) {
                if (professeur != null) {
                    membres.add(professeur.toString());
                }
            }
        }
        return membres;
    }

    private static void remplacerSignatures(List<XWPFParagraph> paragraphes, int indexSignature, Soutenance soutenance) {
        List<String> signatures = new ArrayList<>();
        signatures.add(soutenance.getEncadrant().toString());
        for (Professeur professeur : soutenance.getJury()) {
            signatures.add(professeur.toString());
        }

        XWPFParagraph paragraph = paragraphes.get(indexSignature);
        if (contientPointilles(paragraph.getText())) {
            remplacerPointillesMultiples(paragraph, signatures);
            return;
        }

        XWPFParagraph cible = paragrapheSuivantAvecPointilles(paragraphes, indexSignature, 1);
        remplacerPointillesMultiples(cible, signatures);
    }

    private static String professeurOuVide(List<Professeur> jury, int index) {
        if (jury == null || index >= jury.size() || jury.get(index) == null) {
            return "........................................";
        }
        return jury.get(index).toString();
    }

    private static String texteOuVide(List<String> valeurs, int index) {
        if (valeurs == null || index >= valeurs.size() || valeurs.get(index) == null) {
            return "........................................";
        }
        return valeurs.get(index);
    }

    private static String nettoyerNomFichier(String texte) {
        return valeur(texte).replaceAll("[^a-zA-Z0-9._-]+", "_");
    }

    private static String valeur(String texte) {
        return texte == null || texte.trim().isEmpty() ? "........................................" : texte.trim();
    }

    private static void remplacerValeur(List<XWPFParagraph> paragraphes, int indexLabel, String valeur) {
        XWPFParagraph paragraph = paragraphes.get(indexLabel);
        if (contientPointilles(paragraph.getText())) {
            remplacerPointilles(paragraph, valeur);
            return;
        }
        remplacerPointilles(paragrapheSuivantAvecPointilles(paragraphes, indexLabel, 1), valeur);
    }

    private static XWPFParagraph paragrapheSuivantAvecPointilles(List<XWPFParagraph> paragraphes, int indexDepart,
            int numero) {
        int trouves = 0;
        for (int i = indexDepart + 1; i < paragraphes.size(); i++) {
            XWPFParagraph candidat = paragraphes.get(i);
            if (contientPointilles(candidat.getText())) {
                trouves++;
                if (trouves == numero) {
                    return candidat;
                }
            }
            if (trouves == 0 && texteImportant(candidat.getText())) {
                break;
            }
        }
        return null;
    }

    private static void remplacerPointilles(XWPFParagraph paragraph, String valeur) {
        if (paragraph == null) {
            return;
        }
        String texte = paragraph.getText();
        if (texte == null || texte.isEmpty()) {
            return;
        }
        definirTexte(paragraph, POINTILLES.matcher(texte).replaceFirst(Matcher.quoteReplacement(valeur(valeur))));
    }

    private static void remplacerDerniersPointilles(XWPFParagraph paragraph, String valeur) {
        if (paragraph == null) {
            return;
        }
        String texte = paragraph.getText();
        if (texte == null || texte.isEmpty()) {
            return;
        }
        Matcher matcher = POINTILLES.matcher(texte);
        int debut = -1;
        int fin = -1;
        while (matcher.find()) {
            debut = matcher.start();
            fin = matcher.end();
        }
        if (debut >= 0) {
            definirTexte(paragraph, texte.substring(0, debut) + valeur(valeur) + texte.substring(fin));
        }
    }

    private static void remplacerPointillesMultiples(XWPFParagraph paragraph, List<String> valeurs) {
        if (paragraph == null) {
            return;
        }
        String resultat = paragraph.getText();
        if (resultat == null || resultat.isEmpty()) {
            return;
        }
        for (String valeur : valeurs) {
            resultat = POINTILLES.matcher(resultat).replaceFirst(Matcher.quoteReplacement(valeur(valeur)));
        }
        definirTexte(paragraph, resultat);
    }

    private static boolean contientPointilles(String texte) {
        return texte != null && POINTILLES.matcher(texte).find();
    }

    private static boolean texteImportant(String texte) {
        if (texte == null) {
            return false;
        }
        String normalized = normaliser(texte);
        return normalized.startsWith("filiere")
                || normalized.contains("intitule du rapport")
                || normalized.contains("l'encadrant")
                || normalized.contains("membres du jury")
                || normalized.contains("note du contenu")
                || normalized.startsWith("le :")
                || normalized.startsWith("le:")
                || normalized.contains("signature des membres du jury");
    }

    private static String normaliser(String texte) {
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sansAccents.toLowerCase()
                .replace('’', '\'')
                .replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static void definirTexte(XWPFParagraph paragraph, String texte) {
        List<XWPFRun> runs = paragraph.getRuns();
        if (runs == null || runs.isEmpty()) {
            ecrireTexte(paragraph.createRun(), texte);
            return;
        }
        XWPFRun premier = runs.get(0);
        premier.setText("", 0);
        ecrireTexte(premier, texte);
        for (int i = runs.size() - 1; i > 0; i--) {
            paragraph.removeRun(i);
        }
    }

    private static void ecrireTexte(XWPFRun run, String texte) {
        String[] lignes = texte.split("\\n", -1);
        for (int i = 0; i < lignes.length; i++) {
            if (i > 0) {
                run.addBreak();
            }
            run.setText(lignes[i]);
        }
    }
}
