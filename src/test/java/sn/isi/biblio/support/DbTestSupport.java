package sn.isi.biblio.support;

import sn.isi.biblio.config.DatabaseConnection;

public final class DbTestSupport {

    private DbTestSupport() {
    }

    /**
     * true si la base est joignable. Les tests d'intégration sont ignorés (et non en échec) sinon :
     * « mvn clean package » reste valide sur une machine sans base ni db.properties.
     */
    public static boolean available() {
        try {
            DatabaseConnection.getConnection().close();
            return true;
        } catch (Throwable t) {   // y compris ExceptionInInitializerError (db.properties absent)
            return false;
        }
    }
}
