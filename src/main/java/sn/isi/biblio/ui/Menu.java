package sn.isi.biblio.ui;

import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.exception.DaoException;

import java.util.List;

/**
 * Squelette d'un menu : affiche les options, lit le choix et exécute l'action.
 * Les erreurs métier et d'accès aux données sont affichées en message lisible, jamais en pile d'appels.
 */
public abstract class Menu {

    protected final Console console;

    protected Menu(Console console) {
        this.console = console;
    }

    protected abstract String title();

    protected abstract List<String> options();

    protected abstract void handle(int choice);

    protected String exitLabel() {
        return "Retour";
    }

    public void run() {
        while (true) {
            console.title(title());
            List<String> options = options();
            for (int i = 0; i < options.size(); i++) {
                console.println((i + 1) + ". " + options.get(i));
            }
            console.println("0. " + exitLabel());

            int choice = console.readInt("Votre choix");
            if (choice == 0) {
                return;
            }
            if (choice < 1 || choice > options.size()) {
                console.error("Choix invalide.");
                continue;
            }
            try {
                handle(choice);
            } catch (ConsoleClosedException e) {
                throw e;
            } catch (BusinessRuleException | DaoException e) {
                console.error(e.getMessage());
            } catch (RuntimeException e) {
                console.error("Une erreur inattendue s'est produite : " + e.getMessage());
            }
        }
    }
}
