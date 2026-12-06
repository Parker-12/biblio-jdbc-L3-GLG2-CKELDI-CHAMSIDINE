package sn.isi.biblio.ui;

import java.util.List;

/** Module 6 : réservé à l'étape 7 (requêtes SQL de statistiques). */
public class StatsMenu extends Menu {

    public StatsMenu(Console console) {
        super(console);
    }

    @Override
    protected String title() {
        return "STATISTIQUES";
    }

    @Override
    protected List<String> options() {
        return List.of("Bientôt disponible (étape 7)");
    }

    @Override
    protected void handle(int choice) {
        console.println("Les statistiques seront ajoutées à l'étape 7.");
    }
}
