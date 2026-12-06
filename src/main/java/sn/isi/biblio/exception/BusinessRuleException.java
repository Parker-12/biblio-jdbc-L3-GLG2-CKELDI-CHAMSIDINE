package sn.isi.biblio.exception;

/**
 * Règle métier violée (stock épuisé, trop d'emprunts, retard, suppression refusée...).
 * Non vérifiée : le message est destiné à être affiché tel quel par la couche UI.
 */
public class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
