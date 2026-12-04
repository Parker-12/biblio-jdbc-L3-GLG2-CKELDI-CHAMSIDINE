package sn.isi.biblio;

import sn.isi.biblio.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class Main {
    public static void main(String[] args) {
        try (Connection cnx = DatabaseConnection.getConnection();
             Statement st = cnx.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM book")) {
            rs.next();
            System.out.println("Connexion OK - livres en base : " + rs.getInt(1));
        } catch (SQLException e) {
            System.out.println("Connexion impossible : " + e.getMessage());
        }
    }
}