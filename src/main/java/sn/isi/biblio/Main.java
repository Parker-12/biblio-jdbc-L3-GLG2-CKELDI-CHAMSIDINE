package sn.isi.biblio;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.ui.Console;
import sn.isi.biblio.ui.ConsoleClosedException;
import sn.isi.biblio.ui.MainMenu;

import java.sql.SQLException;

public class Main {

    public static void main(String[] args) {
        if (!databaseReachable()) {
            return;
        }
        try {
            new MainMenu(new Console()).run();
        } catch (ConsoleClosedException e) {
            // fin de la saisie : on quitte proprement
        }
        System.out.println("\nAu revoir !");
    }

    // Vérifie la base au démarrage pour afficher un message clair plutôt qu'une erreur au premier menu.
    private static boolean databaseReachable() {
        try {
            DatabaseConnection.getConnection().close();
            return true;
        } catch (SQLException | RuntimeException e) {
            System.out.println("Connexion à la base impossible : " + e.getMessage());
            System.out.println("Vérifiez que Docker est lancé (docker compose up -d postgres) "
                    + "et le fichier src/main/resources/db.properties.");
            return false;
        }
    }
}
