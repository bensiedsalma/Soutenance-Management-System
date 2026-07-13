package gui.panels;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import les_classes.Affectation;
import les_classes.Etudiant;
import les_classes.Professeur;
import les_classes.Salle;
import les_classes.Soutenance;

public class DashboardPanel extends JPanel {

    public DashboardPanel() {
        this(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }

    public DashboardPanel(List<Etudiant> etudiants, List<Professeur> professeurs, List<Salle> salles,
                          List<Affectation> affectations, List<Soutenance> planning) {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 10));
        stats.add(creerStat("Etudiants", etudiants.size()));
        stats.add(creerStat("Professeurs", professeurs.size()));
        stats.add(creerStat("Salles", salles.size()));
        stats.add(creerStat("Soutenances", planning.size()));
        add(stats, BorderLayout.NORTH);

        JPanel charts = new JPanel(new GridLayout(2, 2, 15, 15));
        JScrollPane profChart = new JScrollPane(new HorizontalBarPanel(compterParEncadrant(affectations)));
        profChart.setBorder(BorderFactory.createTitledBorder("Affectations par Professeur"));
        charts.add(profChart);
        charts.add(new ChartPanel("Soutenances par Filiere", compterParFiliere(planning), false));
        charts.add(new ChartPanel("Langues FR / EN", compterParLangue(etudiants), false));
        charts.add(new SoutenancesJourFilierePanel(compterParJourEtFiliere(planning)));
        add(charts, BorderLayout.CENTER);
    }

    private JPanel creerStat(String titre, int valeur) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(titre));
        JLabel label = new JLabel(String.valueOf(valeur), SwingConstants.CENTER);
        label.setFont(new Font("Arial", Font.BOLD, 28));
        panel.add(label, BorderLayout.CENTER);
        return panel;
    }

    private Map<String, Integer> compterParEncadrant(List<Affectation> affectations) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Affectation affectation : affectations) {
            incrementer(result, affectation.getEncadrant().toString());
        }
        return result;
    }

    private Map<String, Integer> compterParFiliere(List<Soutenance> planning) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Soutenance soutenance : planning) {
            incrementer(result, soutenance.getEtudiant().getFiliere());
        }
        return result;
    }

    private Map<String, Integer> compterParLangue(List<Etudiant> etudiants) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Etudiant etudiant : etudiants) {
            incrementer(result, normaliserLangue(etudiant.getLangueSoutenance()));
        }
        return result;
    }

    private Map<String, Integer> compterParJour(List<Soutenance> planning) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Soutenance soutenance : planning) {
            incrementer(result, soutenance.getDate().toLocalDate().toString());
        }
        return result;
    }

    private Map<String, Map<String, Integer>> compterParJourEtFiliere(List<Soutenance> planning) {
        Map<String, Map<String, Integer>> result = new LinkedHashMap<>();
        for (Soutenance soutenance : planning) {
            String jour = soutenance.getDate().toLocalDate().toString();
            String filiere = soutenance.getEtudiant().getFiliere();
            if (filiere == null || filiere.trim().isEmpty()) {
                filiere = "Non renseigne";
            }
            result.putIfAbsent(jour, new LinkedHashMap<>());
            incrementer(result.get(jour), filiere);
        }
        return result;
    }

    private String normaliserLangue(String langue) {
        if (langue == null) {
            return "Non renseigne";
        }
        String valeur = langue.trim().toLowerCase();
        if (valeur.equals("en") || valeur.equals("eng") || valeur.equals("english") || valeur.equals("anglais")) {
            return "EN";
        }
        if (valeur.equals("fr") || valeur.equals("fre") || valeur.equals("french") || valeur.equals("francais")) {
            return "FR";
        }
        return langue.trim();
    }

    private void incrementer(Map<String, Integer> map, String cle) {
        String valeur = (cle == null || cle.isEmpty()) ? "Non renseigne" : cle;
        map.put(valeur, map.getOrDefault(valeur, 0) + 1);
    }

    private static class ChartPanel extends JPanel {
        private Map<String, Integer> valeurs;
        private boolean lineChart;

        ChartPanel(String titre, Map<String, Integer> valeurs, boolean lineChart) {
            this.valeurs = valeurs;
            this.lineChart = lineChart;
            setBorder(BorderFactory.createTitledBorder(titre));
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(300, 220));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (valeurs.isEmpty()) {
                g2.setColor(Color.DARK_GRAY);
                g2.drawString("Aucune donnee.", 20, 45);
                g2.dispose();
                return;
            }
            if (lineChart) {
                dessinerCourbe(g2);
            } else {
                dessinerHistogramme(g2);
            }
            g2.dispose();
        }

        private void dessinerHistogramme(Graphics2D g2) {
            int left = 45;
            int top = 25;
            int bottom = 45;
            int right = 20;
            int width = getWidth() - left - right;
            int height = getHeight() - top - bottom;
            int max = maxValeur();
            int count = valeurs.size();
            int gap = 8;
            int barWidth = Math.max(8, (width - (count - 1) * gap) / Math.max(1, count));

            g2.setColor(new Color(230, 230, 230));
            g2.drawLine(left, top + height, left + width, top + height);
            g2.drawLine(left, top, left, top + height);

            int index = 0;
            for (Map.Entry<String, Integer> entry : valeurs.entrySet()) {
                int x = left + index * (barWidth + gap);
                int barHeight = (int) ((entry.getValue() / (double) max) * (height - 15));
                int y = top + height - barHeight;
                g2.setColor(new Color(45, 120, 190));
                g2.fillRect(x, y, barWidth, barHeight);
                g2.setColor(Color.DARK_GRAY);
                g2.drawString(String.valueOf(entry.getValue()), x, Math.max(top + 12, y - 4));
                String label = raccourcir(entry.getKey(), Math.max(4, barWidth / 7));
                g2.drawString(label, x, top + height + 18);
                index++;
            }
        }

        private void dessinerCourbe(Graphics2D g2) {
            int left = 45;
            int top = 25;
            int bottom = 45;
            int right = 20;
            int width = getWidth() - left - right;
            int height = getHeight() - top - bottom;
            int max = maxValeur();
            int count = valeurs.size();

            g2.setColor(new Color(230, 230, 230));
            g2.drawLine(left, top + height, left + width, top + height);
            g2.drawLine(left, top, left, top + height);

            int previousX = -1;
            int previousY = -1;
            int index = 0;
            for (Map.Entry<String, Integer> entry : valeurs.entrySet()) {
                int x = count == 1 ? left + width / 2 : left + (index * width) / (count - 1);
                int y = top + height - (int) ((entry.getValue() / (double) max) * (height - 15));
                g2.setColor(new Color(220, 90, 60));
                if (previousX >= 0) {
                    g2.drawLine(previousX, previousY, x, y);
                }
                g2.fillOval(x - 4, y - 4, 8, 8);
                g2.setColor(Color.DARK_GRAY);
                g2.drawString(String.valueOf(entry.getValue()), x - 4, y - 8);
                g2.drawString(raccourcir(entry.getKey(), 10), x - 25, top + height + 18);
                previousX = x;
                previousY = y;
                index++;
            }
        }

        private int maxValeur() {
            int max = 1;
            for (Integer valeur : valeurs.values()) {
                max = Math.max(max, valeur);
            }
            return max;
        }

        private String raccourcir(String text, int max) {
            if (text == null || text.length() <= max) {
                return text;
            }
            return text.substring(0, Math.max(1, max - 1)) + ".";
        }
    }

    private static class HorizontalBarPanel extends JPanel {
        private Map<String, Integer> valeurs;

        HorizontalBarPanel(Map<String, Integer> valeurs) {
            this.valeurs = valeurs;
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(520, Math.max(220, valeurs.size() * 28 + 35)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (valeurs.isEmpty()) {
                g2.setColor(Color.DARK_GRAY);
                g2.drawString("Aucune donnee.", 20, 30);
                g2.dispose();
                return;
            }

            int left = 150;
            int top = 18;
            int rowHeight = 26;
            int barMaxWidth = Math.max(120, getWidth() - left - 55);
            int max = 1;
            for (Integer valeur : valeurs.values()) {
                max = Math.max(max, valeur);
            }

            int index = 0;
            for (Map.Entry<String, Integer> entry : valeurs.entrySet()) {
                int y = top + index * rowHeight;
                int barWidth = (int) ((entry.getValue() / (double) max) * barMaxWidth);
                g2.setColor(Color.DARK_GRAY);
                g2.drawString(raccourcir(entry.getKey(), 22), 8, y + 16);
                g2.setColor(new Color(45, 120, 190));
                g2.fillRect(left, y + 4, Math.max(3, barWidth), 14);
                g2.setColor(Color.DARK_GRAY);
                g2.drawString(String.valueOf(entry.getValue()), left + barWidth + 8, y + 16);
                index++;
            }
            g2.dispose();
        }

        private String raccourcir(String text, int max) {
            if (text == null || text.length() <= max) {
                return text;
            }
            return text.substring(0, Math.max(1, max - 1)) + ".";
        }
    }

    private static class SoutenancesJourFilierePanel extends JPanel {
        private Map<String, Map<String, Integer>> valeurs;
        private List<String> filieres;
        private Color[] couleurs = {
                new Color(45, 120, 190),
                new Color(70, 150, 95),
                new Color(220, 145, 55),
                new Color(150, 95, 170),
                new Color(190, 80, 80)
        };

        SoutenancesJourFilierePanel(Map<String, Map<String, Integer>> valeurs) {
            this.valeurs = valeurs;
            this.filieres = extraireFilieres(valeurs);
            setBorder(BorderFactory.createTitledBorder("Soutenances par Jour / Filiere"));
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(300, 220));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (valeurs.isEmpty()) {
                g2.setColor(Color.DARK_GRAY);
                g2.drawString("Aucune donnee.", 20, 45);
                g2.dispose();
                return;
            }

            int left = 45;
            int top = 30;
            int bottom = 58;
            int right = 25;
            int width = getWidth() - left - right;
            int height = getHeight() - top - bottom;
            int max = maxJour();
            int jours = valeurs.size();
            int groupGap = 16;
            int groupWidth = Math.max(24, (width - (jours - 1) * groupGap) / Math.max(1, jours));
            int barWidth = Math.max(5, groupWidth / Math.max(1, filieres.size()));

            g2.setColor(new Color(230, 230, 230));
            g2.drawLine(left, top + height, left + width, top + height);
            g2.drawLine(left, top, left, top + height);

            int jourIndex = 0;
            for (Map.Entry<String, Map<String, Integer>> entry : valeurs.entrySet()) {
                int groupX = left + jourIndex * (groupWidth + groupGap);
                int total = total(entry.getValue());
                int filiereIndex = 0;
                for (String filiere : filieres) {
                    int valeur = entry.getValue().getOrDefault(filiere, 0);
                    int barHeight = (int) ((valeur / (double) max) * (height - 18));
                    int x = groupX + filiereIndex * barWidth;
                    int y = top + height - barHeight;
                    g2.setColor(couleurs[filiereIndex % couleurs.length]);
                    g2.fillRect(x, y, Math.max(4, barWidth - 2), barHeight);
                    if (valeur > 0) {
                        g2.setColor(Color.DARK_GRAY);
                        g2.drawString(String.valueOf(valeur), x, Math.max(top + 12, y - 4));
                    }
                    filiereIndex++;
                }
                g2.setColor(Color.DARK_GRAY);
                g2.drawString("T=" + total, groupX, top + 14);
                g2.drawString(raccourcir(entry.getKey(), 10), groupX - 8, top + height + 18);
                jourIndex++;
            }

            dessinerLegende(g2, left, getHeight() - 24);
            g2.dispose();
        }

        private List<String> extraireFilieres(Map<String, Map<String, Integer>> valeurs) {
            List<String> result = new ArrayList<>();
            for (Map<String, Integer> parFiliere : valeurs.values()) {
                for (String filiere : parFiliere.keySet()) {
                    if (!result.contains(filiere)) {
                        result.add(filiere);
                    }
                }
            }
            return result;
        }

        private int maxJour() {
            int max = 1;
            for (Map<String, Integer> parFiliere : valeurs.values()) {
                for (Integer valeur : parFiliere.values()) {
                    max = Math.max(max, valeur);
                }
            }
            return max;
        }

        private int total(Map<String, Integer> parFiliere) {
            int total = 0;
            for (Integer valeur : parFiliere.values()) {
                total += valeur;
            }
            return total;
        }

        private void dessinerLegende(Graphics2D g2, int x, int y) {
            int courantX = x;
            for (int i = 0; i < filieres.size(); i++) {
                g2.setColor(couleurs[i % couleurs.length]);
                g2.fillRect(courantX, y - 10, 10, 10);
                g2.setColor(Color.DARK_GRAY);
                String label = raccourcir(filieres.get(i), 8);
                g2.drawString(label, courantX + 14, y);
                courantX += 72;
            }
        }

        private String raccourcir(String text, int max) {
            if (text == null || text.length() <= max) {
                return text;
            }
            return text.substring(0, Math.max(1, max - 1)) + ".";
        }
    }
}
