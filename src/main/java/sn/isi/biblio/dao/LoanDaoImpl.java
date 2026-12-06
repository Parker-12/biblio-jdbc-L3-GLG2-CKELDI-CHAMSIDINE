package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.model.Loan;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LoanDaoImpl implements LoanDao {

    private static final String LOAN_COLUMNS =
            "SELECT id, student_id, book_id, loan_date, due_date, return_date, penalty FROM loan ";

    // Une seule requête avec JOIN pour afficher étudiant + livre.
    private static final String SELECT_DETAIL =
            "SELECT l.id, l.student_id, l.book_id, l.loan_date, l.due_date, l.return_date, l.penalty, "
                    + "CONCAT_WS(' ', s.first_name, s.last_name) AS student_name, b.title AS book_title "
                    + "FROM loan l "
                    + "JOIN student s ON s.id = l.student_id "
                    + "JOIN book b ON b.id = l.book_id ";

    private static final String INSERT =
            "INSERT INTO loan (student_id, book_id, loan_date, due_date, return_date, penalty) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE =
            "UPDATE loan SET student_id = ?, book_id = ?, loan_date = ?, due_date = ?, "
                    + "return_date = ?, penalty = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM loan WHERE id = ?";

    // Condition "return_date IS NULL" : un emprunt déjà rendu n'est jamais rendu deux fois.
    private static final String MARK_RETURNED =
            "UPDATE loan SET return_date = ?, penalty = ? WHERE id = ? AND return_date IS NULL";
    private static final String COUNT_OPEN =
            "SELECT COUNT(*) FROM loan WHERE student_id = ? AND return_date IS NULL";
    private static final String COUNT_OVERDUE =
            "SELECT COUNT(*) FROM loan WHERE student_id = ? AND return_date IS NULL AND due_date < CURRENT_DATE";

    private Loan mapRow(ResultSet rs) throws SQLException {
        Loan loan = new Loan();
        loan.setId(rs.getInt("id"));
        loan.setStudentId(rs.getInt("student_id"));
        loan.setBookId(rs.getInt("book_id"));
        loan.setLoanDate(rs.getObject("loan_date", LocalDate.class));
        loan.setDueDate(rs.getObject("due_date", LocalDate.class));
        loan.setReturnDate(rs.getObject("return_date", LocalDate.class));
        loan.setPenalty(rs.getInt("penalty"));
        return loan;
    }

    private LoanDetail mapDetail(ResultSet rs) throws SQLException {
        Loan loan = mapRow(rs);
        // Jours de retard : jusqu'au retour effectif, ou jusqu'à aujourd'hui si le livre n'est pas rendu.
        LocalDate end = loan.getReturnDate() != null ? loan.getReturnDate() : LocalDate.now();
        int daysLate = (int) Math.max(0, ChronoUnit.DAYS.between(loan.getDueDate(), end));
        return new LoanDetail(loan, rs.getString("student_name"), rs.getString("book_title"), daysLate);
    }

    private List<LoanDetail> queryDetails(String sql, String action, Object... params) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<LoanDetail> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapDetail(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap(action, e);
        }
    }

    private void bind(PreparedStatement ps, Loan loan) throws SQLException {
        ps.setInt(1, loan.getStudentId());
        ps.setInt(2, loan.getBookId());
        ps.setObject(3, loan.getLoanDate());
        ps.setObject(4, loan.getDueDate());
        if (loan.getReturnDate() == null) {
            ps.setNull(5, Types.DATE);
        } else {
            ps.setObject(5, loan.getReturnDate());
        }
        ps.setInt(6, loan.getPenalty());
    }

    // ---------- transaction : la Connection vient de l'appelant, on ne la ferme pas ----------

    @Override
    public Loan save(Connection cnx, Loan loan) {
        try (PreparedStatement ps = cnx.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, loan);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    loan.setId(keys.getInt(1));
                }
            }
            return loan;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Enregistrement de l'emprunt", e);
        }
    }

    @Override
    public Optional<Loan> findById(Connection cnx, int id) {
        try (PreparedStatement ps = cnx.prepareStatement(LOAN_COLUMNS + "WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Lecture de l'emprunt", e);
        }
    }

    @Override
    public boolean markReturned(Connection cnx, int loanId, LocalDate returnDate, int penalty) {
        try (PreparedStatement ps = cnx.prepareStatement(MARK_RETURNED)) {
            ps.setObject(1, returnDate);
            ps.setInt(2, penalty);
            ps.setInt(3, loanId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Enregistrement du retour", e);
        }
    }

    @Override
    public int countOpenByStudent(Connection cnx, int studentId) {
        return count(cnx, COUNT_OPEN, studentId);
    }

    @Override
    public int countOverdueByStudent(Connection cnx, int studentId) {
        return count(cnx, COUNT_OVERDUE, studentId);
    }

    private int count(Connection cnx, String sql, int studentId) {
        try (PreparedStatement ps = cnx.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Comptage des emprunts", e);
        }
    }

    // ---------- contrat générique (une connexion par appel) ----------

    @Override
    public Loan save(Loan loan) {
        try (Connection cnx = DatabaseConnection.getConnection()) {
            return save(cnx, loan);
        } catch (SQLException e) {
            throw SqlErrors.wrap("Enregistrement de l'emprunt", e);
        }
    }

    @Override
    public Optional<Loan> findById(Integer id) {
        try (Connection cnx = DatabaseConnection.getConnection()) {
            return findById(cnx, id);
        } catch (SQLException e) {
            throw SqlErrors.wrap("Lecture de l'emprunt", e);
        }
    }

    @Override
    public List<Loan> findAll() {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(LOAN_COLUMNS + "ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            List<Loan> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Lecture des emprunts", e);
        }
    }

    @Override
    public boolean update(Loan loan) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(UPDATE)) {
            bind(ps, loan);
            ps.setInt(7, loan.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Modification de l'emprunt", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Suppression de l'emprunt", e);
        }
    }

    // ---------- listes ----------

    @Override
    public List<LoanDetail> findOpen() {
        return queryDetails(SELECT_DETAIL + "WHERE l.return_date IS NULL ORDER BY l.due_date, l.id",
                "Lecture des emprunts en cours");
    }

    @Override
    public List<LoanDetail> findOverdue() {
        return queryDetails(SELECT_DETAIL
                        + "WHERE l.return_date IS NULL AND l.due_date < CURRENT_DATE ORDER BY l.due_date, l.id",
                "Lecture des emprunts en retard");
    }

    @Override
    public List<LoanDetail> findByStudentId(int studentId) {
        return queryDetails(SELECT_DETAIL + "WHERE l.student_id = ? ORDER BY l.loan_date DESC, l.id DESC",
                "Lecture de l'historique", studentId);
    }
}
