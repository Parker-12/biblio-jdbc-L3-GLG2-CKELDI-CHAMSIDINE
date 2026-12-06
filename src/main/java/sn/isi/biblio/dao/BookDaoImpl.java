package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.model.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookDaoImpl implements BookDao {

    // Une seule requête avec JOIN pour tout l'affichage : jamais de requêtes successives.
    // CONCAT_WS et LOWER(...) LIKE ... fonctionnent à l'identique sur PostgreSQL et MySQL.
    private static final String SELECT_DETAIL =
            "SELECT b.id, b.isbn, b.title, b.publication_year, b.publisher, b.page_count, "
                    + "b.total_copies, b.available_copies, b.category_id, b.author_id, "
                    + "CONCAT_WS(' ', a.first_name, a.last_name) AS author_name, "
                    + "c.label AS category_label "
                    + "FROM book b "
                    + "JOIN author a ON a.id = b.author_id "
                    + "JOIN category c ON c.id = b.category_id ";

    private static final String INSERT =
            "INSERT INTO book (isbn, title, publication_year, publisher, page_count, "
                    + "total_copies, available_copies, category_id, author_id) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    // available_copies est placé AVANT total_copies : MySQL évalue le SET de gauche à droite,
    // ainsi les deux SGBD utilisent l'ancienne valeur de total_copies.
    // Le stock disponible suit la variation du total ; la contrainte CHECK refuse un stock négatif.
    private static final String UPDATE =
            "UPDATE book SET isbn = ?, title = ?, publication_year = ?, publisher = ?, page_count = ?, "
                    + "available_copies = available_copies + (? - total_copies), total_copies = ?, "
                    + "category_id = ?, author_id = ? WHERE id = ?";

    private static final String DELETE = "DELETE FROM book WHERE id = ?";
    private static final String COUNT = "SELECT COUNT(*) FROM book";
    private static final String HAS_OPEN_LOANS =
            "SELECT COUNT(*) FROM loan WHERE book_id = ? AND return_date IS NULL";
    private static final String DECREMENT =
            "UPDATE book SET available_copies = available_copies - 1 WHERE id = ? AND available_copies > 0";
    private static final String INCREMENT =
            "UPDATE book SET available_copies = available_copies + 1 WHERE id = ? AND available_copies < total_copies";

    private Book mapRow(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setId(rs.getInt("id"));
        book.setIsbn(rs.getString("isbn"));
        book.setTitle(rs.getString("title"));
        book.setPublicationYear(rs.getObject("publication_year", Integer.class));
        book.setPublisher(rs.getString("publisher"));
        book.setPageCount(rs.getObject("page_count", Integer.class));
        book.setTotalCopies(rs.getInt("total_copies"));
        book.setAvailableCopies(rs.getInt("available_copies"));
        book.setCategoryId(rs.getInt("category_id"));
        book.setAuthorId(rs.getInt("author_id"));
        book.setAuthorName(rs.getString("author_name"));
        book.setCategoryLabel(rs.getString("category_label"));
        return book;
    }

    /** Exécute une requête de lecture paramétrée et mappe toutes les lignes. */
    private List<Book> queryList(String sql, String action, Object... params) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Book> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap(action, e);
        }
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private static String like(String keyword) {
        return "%" + keyword.trim().toLowerCase() + "%";
    }

    @Override
    public Book save(Book book) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            setNullableInt(ps, 3, book.getPublicationYear());
            ps.setString(4, book.getPublisher());
            setNullableInt(ps, 5, book.getPageCount());
            ps.setInt(6, book.getTotalCopies());
            ps.setInt(7, book.getTotalCopies());          // un nouveau livre est entièrement disponible
            ps.setInt(8, book.getCategoryId());
            ps.setInt(9, book.getAuthorId());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    book.setId(keys.getInt(1));
                }
            }
            book.setAvailableCopies(book.getTotalCopies());
            return book;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Ajout du livre", e);
        }
    }

    @Override
    public Optional<Book> findById(Integer id) {
        List<Book> list = queryList(SELECT_DETAIL + "WHERE b.id = ?", "Lecture du livre", id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Book> findAll() {
        return queryList(SELECT_DETAIL + "ORDER BY b.title, b.id", "Lecture des livres");
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        List<Book> list = queryList(SELECT_DETAIL + "WHERE b.isbn = ?", "Recherche par ISBN", isbn.trim());
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Book> findByTitle(String keyword) {
        return queryList(SELECT_DETAIL + "WHERE LOWER(b.title) LIKE ? ORDER BY b.title, b.id",
                "Recherche par titre", like(keyword));
    }

    @Override
    public List<Book> findByAuthor(String keyword) {
        String pattern = like(keyword);
        return queryList(SELECT_DETAIL
                        + "WHERE LOWER(CONCAT_WS(' ', a.first_name, a.last_name)) LIKE ? "
                        + "OR LOWER(CONCAT_WS(' ', a.last_name, a.first_name)) LIKE ? "
                        + "ORDER BY b.title, b.id",
                "Recherche par auteur", pattern, pattern);
    }

    @Override
    public List<Book> findByAuthorId(int authorId) {
        return queryList(SELECT_DETAIL + "WHERE b.author_id = ? ORDER BY b.title, b.id",
                "Lecture des livres de l'auteur", authorId);
    }

    @Override
    public List<Book> findByCategoryId(int categoryId) {
        return queryList(SELECT_DETAIL + "WHERE b.category_id = ? ORDER BY b.title, b.id",
                "Lecture des livres de la catégorie", categoryId);
    }

    @Override
    public List<Book> findPage(int page, int size) {
        int safeSize = Math.max(size, 1);
        int offset = (Math.max(page, 1) - 1) * safeSize;
        return queryList(SELECT_DETAIL + "ORDER BY b.title, b.id LIMIT ? OFFSET ?",
                "Lecture de la page de livres", safeSize, offset);
    }

    @Override
    public int count() {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(COUNT);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw SqlErrors.wrap("Comptage des livres", e);
        }
    }

    @Override
    public boolean update(Book book) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(UPDATE)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            setNullableInt(ps, 3, book.getPublicationYear());
            ps.setString(4, book.getPublisher());
            setNullableInt(ps, 5, book.getPageCount());
            ps.setInt(6, book.getTotalCopies());
            ps.setInt(7, book.getTotalCopies());
            ps.setInt(8, book.getCategoryId());
            ps.setInt(9, book.getAuthorId());
            ps.setInt(10, book.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Modification du livre", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Suppression du livre", e);
        }
    }

    @Override
    public boolean hasOpenLoans(int bookId) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(HAS_OPEN_LOANS)) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Vérification des emprunts en cours", e);
        }
    }

    @Override
    public boolean decrementAvailableCopies(Connection cnx, int bookId) {
        return updateStock(cnx, DECREMENT, bookId);
    }

    @Override
    public boolean incrementAvailableCopies(Connection cnx, int bookId) {
        return updateStock(cnx, INCREMENT, bookId);
    }

    // Reçoit la Connection de l'appelant : c'est ce qui place l'opération dans sa transaction.
    // Elle ne ferme donc PAS la connexion, seulement le PreparedStatement.
    private boolean updateStock(Connection cnx, String sql, int bookId) {
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Mise à jour du stock", e);
        }
    }
}
