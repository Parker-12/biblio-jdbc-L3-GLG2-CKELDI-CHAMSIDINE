package sn.isi.biblio.dao;

import sn.isi.biblio.exception.DaoException;

import java.sql.SQLException;

/**
 * Traduit une SQLException en DaoException avec un message lisible.
 * Les codes couvrent PostgreSQL (SQLState) et MySQL (code d'erreur) : le code des DAO reste identique.
 */
final class SqlErrors {

    private SqlErrors() {
    }

    static DaoException wrap(String action, SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        int code = e.getErrorCode();

        if ("23505".equals(state) || ("23000".equals(state) && code == 1062)) {
            return new DaoException(action + " : cette valeur existe déjà (doublon).", e);
        }
        if ("23503".equals(state) || ("23000".equals(state) && (code == 1451 || code == 1452))) {
            return new DaoException(action + " : l'élément est lié à d'autres données (livres, emprunts...) ou introuvable.", e);
        }
        if ("23514".equals(state) || code == 3819) {
            return new DaoException(action + " : une valeur n'est pas autorisée "
                    + "(niveau, exemplaires, pages...).", e);
        }
        return new DaoException(action + " : erreur d'accès à la base de données.", e);
    }
}
