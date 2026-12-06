package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StatsDaoImpl implements StatsDao {

    // Les colonnes non agrégées sont toutes dans le GROUP BY : valable sur PostgreSQL et sur MySQL 8.
    private static final String TOP_BOOKS =
            "SELECT b.id, b.title, CONCAT_WS(' ', a.first_name, a.last_name) AS author_name, "
                    + "COUNT(l.id) AS loan_count "
                    + "FROM book b "
                    + "JOIN loan l ON l.book_id = b.id "
                    + "JOIN author a ON a.id = b.author_id "
                    + "GROUP BY b.id, b.title, a.id, a.first_name, a.last_name "
                    + "ORDER BY loan_count DESC, b.title "
                    + "LIMIT ?";

    // LEFT JOIN : une catégorie sans aucun emprunt apparaît avec 0.
    private static final String LOANS_BY_CATEGORY =
            "SELECT c.id, c.label, COUNT(l.id) AS loan_count "
                    + "FROM category c "
                    + "LEFT JOIN book b ON b.category_id = c.id "
                    + "LEFT JOIN loan l ON l.book_id = b.id "
                    + "GROUP BY c.id, c.label "
                    + "ORDER BY loan_count DESC, c.label";

    private static final String TOP_STUDENTS =
            "SELECT s.id, s.student_number, CONCAT_WS(' ', s.first_name, s.last_name) AS student_name, "
                    + "COUNT(l.id) AS loan_count "
                    + "FROM student s "
                    + "JOIN loan l ON l.student_id = s.id "
                    + "GROUP BY s.id, s.student_number, s.first_name, s.last_name "
                    + "ORDER BY loan_count DESC, s.last_name, s.first_name "
                    + "LIMIT ?";

    // NULLIF évite la division par zéro quand le fonds est vide ; COALESCE renvoie alors 0.
    private static final String OCCUPANCY =
            "SELECT COALESCE(SUM(total_copies), 0) AS total_copies, "
                    + "COALESCE(SUM(total_copies - available_copies), 0) AS borrowed_copies, "
                    + "COALESCE(ROUND(100.0 * SUM(total_copies - available_copies) "
                    + "/ NULLIF(SUM(total_copies), 0), 1), 0) AS rate "
                    + "FROM book";

    @Override
    public List<BookStat> topBooks(int limit) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(TOP_BOOKS)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<BookStat> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new BookStat(rs.getInt("id"), rs.getString("title"),
                            rs.getString("author_name"), rs.getInt("loan_count")));
                }
                return list;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Statistique des livres", e);
        }
    }

    @Override
    public List<CategoryStat> loansByCategory() {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(LOANS_BY_CATEGORY);
             ResultSet rs = ps.executeQuery()) {
            List<CategoryStat> list = new ArrayList<>();
            while (rs.next()) {
                list.add(new CategoryStat(rs.getInt("id"), rs.getString("label"), rs.getInt("loan_count")));
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Statistique des catégories", e);
        }
    }

    @Override
    public List<StudentStat> topStudents(int limit) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(TOP_STUDENTS)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<StudentStat> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new StudentStat(rs.getInt("id"), rs.getString("student_number"),
                            rs.getString("student_name"), rs.getInt("loan_count")));
                }
                return list;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Statistique des étudiants", e);
        }
    }

    @Override
    public Occupancy occupancy() {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(OCCUPANCY);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return new Occupancy(rs.getInt("total_copies"), rs.getInt("borrowed_copies"), rs.getDouble("rate"));
        } catch (SQLException e) {
            throw SqlErrors.wrap("Taux d'occupation", e);
        }
    }
}
