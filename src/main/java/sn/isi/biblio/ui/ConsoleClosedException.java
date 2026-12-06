package sn.isi.biblio.ui;

/** La saisie clavier est terminée (fin du flux) : l'application doit s'arrêter proprement. */
public class ConsoleClosedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConsoleClosedException() {
        super("Fin de la saisie.");
    }
}
