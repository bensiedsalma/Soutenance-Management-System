package Data;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import les_classes.Affectation;
import les_classes.Professeur;
import les_classes.Soutenance;

public class PdfExporter {
    private static final Charset PDF_CHARSET = Charset.forName("windows-1252");

    public static void exporterAffectations(List<Affectation> affectations, File fichier) throws Exception {
        String[] titres = {"CNE", "Etudiant", "Encadrant", "Filiere"};
        int[] largeurs = {110, 240, 110, 180};
        List<String[]> lignes = new ArrayList<>();
        List<Professeur[]> professeursParLigne = new ArrayList<>();
        for (Affectation affectation : affectations) {
            lignes.add(new String[] {
                    affectation.getEtudiant().getcne(),
                    affectation.getEtudiant().getNomComplet(),
                    affectation.getEncadrant().toString(),
                    affectation.getEtudiant().getFiliere()
            });
            professeursParLigne.add(new Professeur[] {null, null, affectation.getEncadrant(), null});
        }
        ecrireTableauPdf("Affectations", titres, lignes, professeursParLigne, null, largeurs, fichier);
    }

    public static void exporterPlanning(List<Soutenance> planning, File fichier) throws Exception {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        String[] titres = {"Encadrant", "Jury membre 1", "Jury membre 2", "Date", "Heure", "Etudiant", "Filiere", "Salle"};
        int[] largeurs = {126, 126, 126, 68, 45, 145, 70, 64};
        List<String[]> lignes = new ArrayList<>();
        List<Professeur[]> professeursParLigne = new ArrayList<>();
        List<double[][]> couleursCellulesParLigne = new ArrayList<>();
        for (Soutenance soutenance : planning) {
            Professeur jury1 = professeurJury(soutenance, 0);
            Professeur jury2 = professeurJury(soutenance, 1);
            String heure = soutenance.getDate().format(timeFormatter);
            lignes.add(new String[] {
                    soutenance.getEncadrant().toString(),
                    texteProfesseur(jury1),
                    texteProfesseur(jury2),
                    soutenance.getDate().format(dateFormatter),
                    heure,
                    soutenance.getEtudiant().getNomComplet(),
                    soutenance.getEtudiant().getFiliere(),
                    soutenance.getSalle().toString()
            });
            professeursParLigne.add(new Professeur[] {soutenance.getEncadrant(), jury1, jury2, null, null, null, null, null});
            double[][] couleursCellules = new double[titres.length][];
            couleursCellules[4] = couleurHeure(heure);
            couleursCellulesParLigne.add(couleursCellules);
        }
        ecrireTableauPdf("Planning", titres, lignes, professeursParLigne, couleursCellulesParLigne, largeurs, fichier);
    }

    public static void exporterEmploi(List<Soutenance> emploi, List<Professeur> professeurs, File fichier) throws Exception {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
        List<String> lignes = new ArrayList<>();
        lignes.add("Date | Heure | Etudiant | Salle | Professeur | Role");
        for (int i = 0; i < emploi.size(); i++) {
            Soutenance soutenance = emploi.get(i);
            Professeur professeur = professeurs == null || i >= professeurs.size() ? null : professeurs.get(i);
            lignes.add(soutenance.getDate().format(dateFormatter) + " | "
                    + soutenance.getDate().format(timeFormatter) + " | "
                    + soutenance.getEtudiant().getNomComplet() + " | "
                    + soutenance.getSalle() + " | "
                    + (professeur == null ? juryText(soutenance.getJury()) : professeur.toString()) + " | "
                    + roleText(soutenance, professeur));
        }
        ecrirePdf("Emploi Professeur", lignes, fichier);
    }

    private static void ecrirePdf(String titre, List<String> lignes, File fichier) throws Exception {
        List<String> lignesPdf = new ArrayList<>();
        lignesPdf.add(titre);
        lignesPdf.add("");
        for (String ligne : lignes) {
            lignesPdf.addAll(decouper(ligne, 112));
        }

        List<String> pages = new ArrayList<>();
        StringBuilder page = new StringBuilder();
        int lignePage = 0;
        for (String ligne : lignesPdf) {
            if (lignePage == 0) {
                page.append("BT\n/F1 10 Tf\n50 800 Td\n");
            }
            page.append("(").append(echapper(ligne)).append(") Tj\n0 -16 Td\n");
            lignePage++;
            if (lignePage == 46) {
                page.append("ET\n");
                pages.add(page.toString());
                page = new StringBuilder();
                lignePage = 0;
            }
        }
        if (lignePage > 0) {
            page.append("ET\n");
            pages.add(page.toString());
        }

        List<byte[]> objets = new ArrayList<>();
        objets.add("<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.ISO_8859_1));
        objets.add(new byte[0]);

        List<Integer> pageRefs = new ArrayList<>();
        for (String contenu : pages) {
            String streamText = contenu + "\n";
            byte[] stream = streamText.getBytes(PDF_CHARSET);
            int contenuRef = objets.size() + 1;
            objets.add(("<< /Length " + stream.length + " >>\nstream\n" + streamText + "endstream")
                    .getBytes(PDF_CHARSET));
            int pageRef = objets.size() + 1;
            pageRefs.add(pageRef);
            objets.add(("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                    + "/Resources << /Font << /F1 << /Type /Font /Subtype /Type1 /BaseFont /Helvetica "
                    + "/Encoding /WinAnsiEncoding >> >> >> "
                    + "/Contents " + contenuRef + " 0 R >>").getBytes(StandardCharsets.ISO_8859_1));
        }

        StringBuilder kids = new StringBuilder();
        for (Integer ref : pageRefs) {
            kids.append(ref).append(" 0 R ");
        }
        objets.set(1, ("<< /Type /Pages /Kids [" + kids + "] /Count " + pageRefs.size() + " >>")
                .getBytes(StandardCharsets.ISO_8859_1));

        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        sortie.write("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (int i = 0; i < objets.size(); i++) {
            offsets.add(sortie.size());
            sortie.write(((i + 1) + " 0 obj\n").getBytes(StandardCharsets.ISO_8859_1));
            sortie.write(objets.get(i));
            sortie.write("\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        }
        int xref = sortie.size();
        sortie.write(("xref\n0 " + (objets.size() + 1) + "\n").getBytes(StandardCharsets.ISO_8859_1));
        sortie.write("0000000000 65535 f \n".getBytes(StandardCharsets.ISO_8859_1));
        for (int i = 1; i < offsets.size(); i++) {
            sortie.write(String.format("%010d 00000 n \n", offsets.get(i)).getBytes(StandardCharsets.ISO_8859_1));
        }
        sortie.write(("trailer\n<< /Size " + (objets.size() + 1) + " /Root 1 0 R >>\nstartxref\n"
                + xref + "\n%%EOF").getBytes(StandardCharsets.ISO_8859_1));

        try (FileOutputStream fos = new FileOutputStream(fichier)) {
            fos.write(sortie.toByteArray());
        }
    }

    private static void ecrireTableauPdf(String titre, String[] titres, List<String[]> lignes,
            List<Professeur[]> professeursParLigne, List<double[][]> couleursCellulesParLigne,
            int[] largeurs, File fichier) throws Exception {
        double pageLargeur = 842;
        double pageHauteur = 595;
        double margeX = 28;
        double yDepart = 548;
        double hauteurLigne = 22;
        double padding = 4;
        int maxLignesParPage = 21;

        List<String> pages = new ArrayList<>();
        int index = 0;
        do {
            StringBuilder page = new StringBuilder();
            texte(page, 28, 570, 14, titre);
            double y = yDepart;
            dessinerLigneTableau(page, margeX, y, hauteurLigne, largeurs, titres, null, null, -1, padding);
            y -= hauteurLigne;
            int fin = Math.min(index + maxLignesParPage, lignes.size());
            for (; index < fin; index++) {
                double[][] couleursCellules = couleursCellulesParLigne == null ? null
                        : couleursCellulesParLigne.get(index);
                dessinerLigneTableau(page, margeX, y, hauteurLigne, largeurs, lignes.get(index),
                        professeursParLigne.get(index), couleursCellules, index, padding);
                y -= hauteurLigne;
            }
            pages.add(page.toString());
        } while (index < lignes.size());

        List<byte[]> objets = new ArrayList<>();
        objets.add("<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.ISO_8859_1));
        objets.add(new byte[0]);

        List<Integer> pageRefs = new ArrayList<>();
        for (String contenu : pages) {
            byte[] stream = contenu.getBytes(PDF_CHARSET);
            int contenuRef = objets.size() + 1;
            objets.add(("<< /Length " + stream.length + " >>\nstream\n" + contenu + "endstream")
                    .getBytes(PDF_CHARSET));
            int pageRef = objets.size() + 1;
            pageRefs.add(pageRef);
            objets.add(("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + (int) pageLargeur + " "
                    + (int) pageHauteur + "] "
                    + "/Resources << /Font << /F1 << /Type /Font /Subtype /Type1 /BaseFont /Helvetica "
                    + "/Encoding /WinAnsiEncoding >> /F2 << /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold "
                    + "/Encoding /WinAnsiEncoding >> >> >> "
                    + "/Contents " + contenuRef + " 0 R >>").getBytes(StandardCharsets.ISO_8859_1));
        }

        StringBuilder kids = new StringBuilder();
        for (Integer ref : pageRefs) {
            kids.append(ref).append(" 0 R ");
        }
        objets.set(1, ("<< /Type /Pages /Kids [" + kids + "] /Count " + pageRefs.size() + " >>")
                .getBytes(StandardCharsets.ISO_8859_1));

        ecrireObjetsPdf(objets, fichier);
    }

    private static void dessinerLigneTableau(StringBuilder page, double x, double y, double hauteur, int[] largeurs,
            String[] valeurs, Professeur[] professeurs, double[][] couleursCellules, int ligneIndex, double padding) {
        double courantX = x;
        boolean header = ligneIndex < 0;
        for (int i = 0; i < largeurs.length; i++) {
            if (header) {
                rectangle(page, courantX, y, largeurs[i], hauteur, 0.78, 0.84, 0.92);
            } else if (professeurs != null && i < professeurs.length && professeurs[i] != null) {
                double[] couleur = couleurProfesseur(professeurs[i]);
                rectangle(page, courantX, y, largeurs[i], hauteur, couleur[0], couleur[1], couleur[2]);
            } else if (couleursCellules != null && i < couleursCellules.length && couleursCellules[i] != null) {
                double[] couleur = couleursCellules[i];
                rectangle(page, courantX, y, largeurs[i], hauteur, couleur[0], couleur[1], couleur[2]);
            } else {
                double[] couleur = couleurCellule(ligneIndex);
                rectangle(page, courantX, y, largeurs[i], hauteur, couleur[0], couleur[1], couleur[2]);
            }
            bordure(page, courantX, y, largeurs[i], hauteur);
            String valeur = i < valeurs.length ? valeurs[i] : "";
            texte(page, courantX + padding, y + 7, header ? 8 : 7, limiter(valeur, largeurs[i] / 4), header);
            courantX += largeurs[i];
        }
    }

    private static void rectangle(StringBuilder page, double x, double y, double largeur, double hauteur,
            double r, double g, double b) {
        page.append(format(r)).append(" ").append(format(g)).append(" ").append(format(b)).append(" rg\n")
                .append(format(x)).append(" ").append(format(y)).append(" ")
                .append(format(largeur)).append(" ").append(format(hauteur)).append(" re f\n");
    }

    private static void bordure(StringBuilder page, double x, double y, double largeur, double hauteur) {
        page.append("0.25 0.25 0.25 RG\n0.4 w\n")
                .append(format(x)).append(" ").append(format(y)).append(" ")
                .append(format(largeur)).append(" ").append(format(hauteur)).append(" re S\n");
    }

    private static void texte(StringBuilder page, double x, double y, int taille, String texte) {
        texte(page, x, y, taille, texte, false);
    }

    private static void texte(StringBuilder page, double x, double y, int taille, String texte, boolean gras) {
        page.append("0 0 0 rg\nBT\n/")
                .append(gras ? "F2" : "F1")
                .append(" ").append(taille).append(" Tf\n")
                .append(format(x)).append(" ").append(format(y)).append(" Td\n(")
                .append(echapper(texte)).append(") Tj\nET\n");
    }

    private static void ecrireObjetsPdf(List<byte[]> objets, File fichier) throws Exception {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        sortie.write("%PDF-1.4\n".getBytes(StandardCharsets.ISO_8859_1));
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (int i = 0; i < objets.size(); i++) {
            offsets.add(sortie.size());
            sortie.write(((i + 1) + " 0 obj\n").getBytes(StandardCharsets.ISO_8859_1));
            sortie.write(objets.get(i));
            sortie.write("\nendobj\n".getBytes(StandardCharsets.ISO_8859_1));
        }
        int xref = sortie.size();
        sortie.write(("xref\n0 " + (objets.size() + 1) + "\n").getBytes(StandardCharsets.ISO_8859_1));
        sortie.write("0000000000 65535 f \n".getBytes(StandardCharsets.ISO_8859_1));
        for (int i = 1; i < offsets.size(); i++) {
            sortie.write(String.format("%010d 00000 n \n", offsets.get(i)).getBytes(StandardCharsets.ISO_8859_1));
        }
        sortie.write(("trailer\n<< /Size " + (objets.size() + 1) + " /Root 1 0 R >>\nstartxref\n"
                + xref + "\n%%EOF").getBytes(StandardCharsets.ISO_8859_1));

        try (FileOutputStream fos = new FileOutputStream(fichier)) {
            fos.write(sortie.toByteArray());
        }
    }

    private static List<String> decouper(String texte, int taille) {
        List<String> lignes = new ArrayList<>();
        String restant = texte == null ? "" : texte;
        while (restant.length() > taille) {
            int limite = restant.lastIndexOf(' ', taille);
            if (limite <= 0) {
                limite = taille;
            }
            lignes.add(restant.substring(0, limite));
            restant = restant.substring(limite).trim();
        }
        lignes.add(restant);
        return lignes;
    }

    private static String echapper(String texte) {
        return (texte == null ? "" : texte).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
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
            return soutenance.getEncadrant().equals(professeur) ? "Encadrant" : "Jury";
        }
        StringBuilder text = new StringBuilder("Encadrant: ");
        text.append(soutenance.getEncadrant());
        text.append(" | Jury: ");
        boolean premierJury = true;
        for (Professeur p : soutenance.getJury()) {
            if (p.equals(soutenance.getEncadrant())) {
                continue;
            }
            if (!premierJury) {
                text.append(", ");
            }
            text.append(p);
            premierJury = false;
        }
        return text.toString();
    }

    private static Professeur professeurJury(Soutenance soutenance, int index) {
        List<Professeur> jury = soutenance.getJury();
        if (jury == null || index < 0 || index >= jury.size()) {
            return null;
        }
        return jury.get(index);
    }

    private static String texteProfesseur(Professeur professeur) {
        return professeur == null ? "" : professeur.toString();
    }

    private static double[] couleurProfesseur(Professeur professeur) {
        double[][] couleursPdfReference = {
                {0.742188, 0.84375, 0.933594},
                {1.0, 1.0, 0.0},
                {0.574219, 0.816406, 0.312988},
                {0.777344, 0.878906, 0.707031},
                {0.777344, 0.3479, 0.065918},
                {0.0, 0.691406, 0.312988},
                {0.675781, 0.726563, 0.792969},
                {1.0, 0.601563, 1.0},
                {0.437988, 0.187988, 0.628906},
                {0.601563, 1.0, 0.601563},
                {1.0, 0.0, 0.397949},
                {1.0, 0.601563, 0.601563},
                {1.0, 0.851563, 0.397949},
                {0.800781, 0.0, 0.601563},
                {0.0, 1.0, 0.0},
                {0.397949, 1.0, 1.0},
                {0.988281, 0.894531, 0.839844},
                {0.0, 0.0, 1.0},
                {0.957031, 0.691406, 0.519531},
                {0.266113, 0.445068, 0.769531},
                {0.867188, 0.921875, 0.96875},
                {0.422119, 0.22998, 0.0859375},
                {0.0, 0.691406, 0.941406},
                {1.0, 0.0, 0.0},
                {1.0, 0.601563, 0.0},
                {0.5, 0.5, 0.0},
                {0.800781, 0.800781, 0.0}
        };
        int id = professeur == null ? 0 : professeur.getId();
        return couleursPdfReference[Math.abs(id) % couleursPdfReference.length];
    }

    private static double[] couleurCellule(int ligneIndex) {
        if (ligneIndex % 2 == 0) {
            return new double[] {0.96, 0.98, 1.00};
        }
        return new double[] {0.92, 0.95, 0.98};
    }

    private static double[] couleurHeure(String heure) {
        double[][] couleursHeures = {
                {0.867188, 0.921875, 0.96875},
                {0.886719, 0.9375, 0.855469},
                {1.0, 0.949219, 0.800781},
                {0.988281, 0.894531, 0.839844},
                {0.914063, 0.820313, 0.863281},
                {0.851563, 0.824219, 0.914063},
                {0.816406, 0.878906, 0.890625},
                {0.949219, 0.863281, 0.859375}
        };
        int hash = heure == null ? 0 : heure.hashCode();
        return couleursHeures[Math.abs(hash) % couleursHeures.length];
    }

    private static double[] hsbVersRgb(double hue, double saturation, double brightness) {
        double h = (hue - Math.floor(hue)) * 6.0;
        double f = h - Math.floor(h);
        double p = brightness * (1.0 - saturation);
        double q = brightness * (1.0 - f * saturation);
        double t = brightness * (1.0 - (1.0 - f) * saturation);

        switch ((int) Math.floor(h)) {
            case 0:
                return new double[] {brightness, t, p};
            case 1:
                return new double[] {q, brightness, p};
            case 2:
                return new double[] {p, brightness, t};
            case 3:
                return new double[] {p, q, brightness};
            case 4:
                return new double[] {t, p, brightness};
            default:
                return new double[] {brightness, p, q};
        }
    }

    private static String limiter(String texte, int max) {
        String valeur = texte == null ? "" : texte;
        if (valeur.length() <= max) {
            return valeur;
        }
        if (max <= 3) {
            return valeur.substring(0, max);
        }
        return valeur.substring(0, max - 3) + "...";
    }

    private static String format(double valeur) {
        return String.format(Locale.US, "%.2f", valeur);
    }
}
