package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoryDaoImpl implements CategoryDao {

    private static final String INSERT = "INSERT INTO category (label) VALUES (?)";
    private static final String SELECT_BY_ID = "SELECT id, label FROM category WHERE id = ?";
    private static final String SELECT_ALL = "SELECT id, label FROM category ORDER BY label";
    private static final String SELECT_BY_LABEL = "SELECT id, label FROM category WHERE LOWER(label) = LOWER(?)";
    private static final String UPDATE = "UPDATE category SET label = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM category WHERE id = ?";
    private static final String COUNT_BOOKS = "SELECT COUNT(*) FROM book WHERE category_id = ?";
    private static final String SELECT_WITH_COUNT =
            "SELECT c.id, c.label, COUNT(b.id) AS book_count "
                    + "FROM category c LEFT JOIN book b ON b.category_id = c.id "
                    + "GROUP BY c.id, c.label ORDER BY c.label";

    private Category mapRow(ResultSet rs) throws SQLException {
        return new Category(rs.getInt("id"), rs.getString("label"));
    }

    @Override
    public Category save(Category category) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, category.getLabel());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    category.setId(keys.getInt(1));
                }
            }
            return category;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Ajout de la catégorie", e);
        }
    }

    @Override
    public Optional<Category> findById(Integer id) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(SELECT_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Lecture de la catégorie", e);
        }
    }

    @Override
    public List<Category> findAll() {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<Category> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Lecture des catégories", e);
        }
    }

    @Override
    public Optional<Category> findByLabel(String label) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(SELECT_BY_LABEL)) {
            ps.setString(1, label);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Recherche de la catégorie", e);
        }
    }

    @Override
    public List<CategoryCount> findAllWithBookCount() {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(SELECT_WITH_COUNT);
             ResultSet rs = ps.executeQuery()) {
            List<CategoryCount> list = new ArrayList<>();
            while (rs.next()) {
                list.add(new CategoryCount(mapRow(rs), rs.getInt("book_count")));
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Lecture des catégories", e);
        }
    }

    @Override
    public int countBooks(int categoryId) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(COUNT_BOOKS)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Comptage des livres", e);
        }
    }

    @Override
    public boolean update(Category category) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(UPDATE)) {
            ps.setString(1, category.getLabel());
            ps.setInt(2, category.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Modification de la catégorie", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Suppression de la catégorie", e);
        }
    }
}
