package sn.isi.biblio.exception;

/**
 * Erreur d'accès aux données. Non vérifiée : les SQLException sont capturées
 * dans les DAO et relancées sous cette forme.
 */
public class DaoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DaoException(String message) {
        super(message);
    }

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
