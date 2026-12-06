package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.model.Author;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AuthorDaoImpl implements AuthorDao {

    private static final String COLUMNS = "SELECT id, last_name, first_name, nationality FROM author ";
    private static final String INSERT =
            "INSERT INTO author (last_name, first_name, nationality) VALUES (?, ?, ?)";
    private static final String UPDATE =
            "UPDATE author SET last_name = ?, first_name = ?, nationality = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM author WHERE id = ?";
    private static final String COUNT_BOOKS = "SELECT COUNT(*) FROM book WHERE author_id = ?";

    private Author mapRow(ResultSet rs) throws SQLException {
        return new Author(rs.getInt("id"), rs.getString("last_name"),
                rs.getString("first_name"), rs.getString("nationality"));
    }

    private List<Author> queryList(String sql, String action, Object... params) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Author> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap(action, e);
        }
    }

    @Override
    public Author save(Author author) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, author.getLastName());
            ps.setString(2, author.getFirstName());
            ps.setString(3, author.getNationality());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    author.setId(keys.getInt(1));
                }
            }
            return author;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Ajout de l'auteur", e);
        }
    }

    @Override
    public Optional<Author> findById(Integer id) {
        List<Author> list = queryList(COLUMNS + "WHERE id = ?", "Lecture de l'auteur", id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Author> findAll() {
        return queryList(COLUMNS + "ORDER BY last_name, first_name, id", "Lecture des auteurs");
    }

    @Override
    public List<Author> findByName(String keyword) {
        String pattern = "%" + keyword.trim().toLowerCase() + "%";
        return queryList(COLUMNS
                        + "WHERE LOWER(CONCAT_WS(' ', first_name, last_name)) LIKE ? "
                        + "OR LOWER(CONCAT_WS(' ', last_name, first_name)) LIKE ? "
                        + "ORDER BY last_name, first_name, id",
                "Recherche de l'auteur", pattern, pattern);
    }

    @Override
    public int countBooks(int authorId) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(COUNT_BOOKS)) {
            ps.setInt(1, authorId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Comptage des livres de l'auteur", e);
        }
    }

    @Override
    public boolean update(Author author) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(UPDATE)) {
            ps.setString(1, author.getLastName());
            ps.setString(2, author.getFirstName());
            ps.setString(3, author.getNationality());
            ps.setInt(4, author.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Modification de l'auteur", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Suppression de l'auteur", e);
        }
    }
}
