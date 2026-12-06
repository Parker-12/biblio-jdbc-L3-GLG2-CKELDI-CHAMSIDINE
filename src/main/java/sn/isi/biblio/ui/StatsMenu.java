package sn.isi.biblio.ui;

import sn.isi.biblio.dao.StatsDao.Occupancy;
import sn.isi.biblio.service.StatsService;

import java.util.ArrayList;
import java.util.List;

public class StatsMenu extends Menu {

    private static final int BAR_WIDTH = 20;

    private final StatsService service;

    public StatsMenu(Console console, StatsService service) {
        super(console);
        this.service = service;
    }

    @Override
    protected String title() {
        return "STATISTIQUES";
    }

    @Override
    protected List<String> options() {
        return List.of("5 livres les plus empruntés", "Emprunts par catégorie",
                "5 étudiants les plus actifs", "Taux d'occupation du fonds", "Tableau de bord complet");
    }

    @Override
    protected void handle(int choice) {
        switch (choice) {
            case 1 -> topBooks();
            case 2 -> byCategory();
            case 3 -> topStudents();
            case 4 -> occupancy();
            case 5 -> {
                topBooks();
                byCategory();
                topStudents();
                occupancy();
            }
            default -> console.error("Choix invalide.");
        }
    }

    private void topBooks() {
        console.title("Les 5 livres les plus empruntés");
        console.table(List.of("Rang", "Titre", "Auteur", "Emprunts"), number(service.topBooks().stream()
                .map(b -> List.of(b.title(), b.authorName(), String.valueOf(b.loanCount()))).toList()));
    }

    private void byCategory() {
        console.title("Nombre d'emprunts par catégorie");
        int max = service.loansByCategory().stream().mapToInt(c -> c.loanCount()).max().orElse(0);
        console.table(List.of("Catégorie", "Emprunts", ""), service.loansByCategory().stream()
                .map(c -> List.of(c.label(), String.valueOf(c.loanCount()), bar(c.loanCount(), max))).toList());
    }

    private void topStudents() {
        console.title("Les 5 étudiants les plus actifs");
        console.table(List.of("Rang", "Matricule", "Étudiant", "Emprunts"), number(service.topStudents().stream()
                .map(s -> List.of(s.studentNumber(), s.studentName(), String.valueOf(s.loanCount()))).toList()));
    }

    private void occupancy() {
        console.title("Taux d'occupation du fonds");
        Occupancy o = service.occupancy();
        console.println("Exemplaires empruntés : " + o.borrowedCopies() + " sur " + o.totalCopies());
        console.println("Taux d'occupation     : " + o.ratePercent() + " %  "
                + bar((int) Math.round(o.ratePercent()), 100));
    }

    /** Ajoute une colonne « Rang » (1, 2, 3...) devant chaque ligne. */
    private List<List<String>> number(List<List<String>> rows) {
        ArrayList<List<String>> numbered = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            ArrayList<String> row = new ArrayList<>();
            row.add(String.valueOf(i + 1));
            row.addAll(rows.get(i));
            numbered.add(row);
        }
        return numbered;
    }

    private String bar(int value, int max) {
        int filled = max <= 0 ? 0 : (int) Math.round((double) value / max * BAR_WIDTH);
        return "#".repeat(filled);
    }
}
