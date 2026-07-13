package algorithms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import les_classes.Affectation;
import les_classes.Etudiant;
import les_classes.Professeur;

public class AffectationAlgorithm {
    public  List<Affectation> affecter(List<Etudiant> etudiants, List<Professeur> professeurs) {
        List<Affectation> resultats = new ArrayList<>();
        Map<Professeur, Integer> charges = new HashMap<>();
        Random random = new Random();
        for (Etudiant e : etudiants) {
            List<Professeur> compatibles = new ArrayList<>();
            if (estAnglais(e.getLangueSoutenance())) {
                for (Professeur p : professeurs) {
                    if (estProfAnglais(p)) {
                        compatibles.add(p);
                    }
                }
            } else {
            	 for (Professeur p : professeurs) {
                     if (!estProfAnglais(p)) {
                         compatibles.add(p);
                     }
                 }
            }
            if (compatibles.isEmpty()) {
                continue;
            }
            int min = charges.getOrDefault(compatibles.get(0), 0);
            for (Professeur p : compatibles) {
                int charge = charges.getOrDefault(p, 0);
                if (charge < min) {
                    min = charge;
                }
            }
            List<Professeur> minimums = new ArrayList<>();
            for (Professeur p : compatibles) {
                if (charges.getOrDefault(p, 0) == min) {
                    minimums.add(p);
                }
            }
            Professeur choisi =minimums.get(random.nextInt(minimums.size()));
            resultats.add(new Affectation(e, choisi));
            charges.put(choisi, charges.getOrDefault(choisi, 0) + 1);
        }
        return resultats;
    }

    private boolean estAnglais(String langue) {
        if (langue == null) {
            return false;
        }
        String valeur = langue.trim().toLowerCase();
        return valeur.equals("ang") || valeur.equals("en") || valeur.equals("eng")
                || valeur.equals("english") || valeur.equals("anglais");
    }

    private boolean estProfAnglais(Professeur professeur) {
        if (professeur.getdiscpline() == null) {
            return false;
        }
        String discipline = professeur.getdiscpline().trim().toLowerCase();
        return discipline.contains("anglais") || discipline.contains("english");
    }
}
