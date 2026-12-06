package sn.isi.biblio.service;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.BookDaoImpl;
import sn.isi.biblio.dao.LoanDao;
import sn.isi.biblio.dao.LoanDao.LoanDetail;
import sn.isi.biblio.dao.LoanDaoImpl;
import sn.isi.biblio.dao.StudentDao;
import sn.isi.biblio.dao.StudentDaoImpl;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.model.Loan;
import sn.isi.biblio.model.Student;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Règles métier et transactions des emprunts et des retours. */
public class LoanService {

    public static final int MAX_OPEN_LOANS = 3;
    public static final int PENALTY_PER_DAY = 100;   // FCFA par jour de retard

    private final LoanDao loanDao;
    private final BookDao bookDao;
    private final StudentDao studentDao;

    public LoanService() {
        this(new LoanDaoImpl(), new BookDaoImpl(), new StudentDaoImpl());
    }

    // Constructeur avec les DAO en paramètres : permet de les remplacer dans les tests JUnit.
    public LoanService(LoanDao loanDao, BookDao bookDao, StudentDao studentDao) {
        this.loanDao = loanDao;
        this.bookDao = bookDao;
        this.studentDao = studentDao;
    }

    /** Emprunt + décrémentation du stock dans UNE seule transaction. */
    public Loan borrowBook(int studentId, int bookId) {
        Book book = bookDao.findById(bookId)
                .orElseThrow(() -> new BusinessRuleException("Livre introuvable (id " + bookId + ")."));

        try (Connection cnx = DatabaseConnection.getConnection()) {
            cnx.setAutoCommit(false);
            try {
                checkBusinessRules(cnx, studentId, book);
                Loan loan = loanDao.save(cnx, new Loan(studentId, bookId));
                // Le stock est contrôlé de façon atomique (available_copies > 0) : si un autre emprunt
                // a pris le dernier exemplaire entre-temps, rien n'est décrémenté et tout est annulé.
                if (!bookDao.decrementAvailableCopies(cnx, bookId)) {
                    throw new BusinessRuleException("Aucun exemplaire disponible pour « " + book.getTitle() + " ».");
                }
                cnx.commit();
                return loan;
            } catch (Exception ex) {
                cnx.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DaoException("Emprunt impossible", ex);
        }
    }

    /** Retour + réincrémentation du stock + pénalité éventuelle, dans UNE seule transaction. */
    public Loan returnBook(int loanId) {
        try (Connection cnx = DatabaseConnection.getConnection()) {
            cnx.setAutoCommit(false);
            try {
                Loan loan = loanDao.findById(cnx, loanId)
                        .orElseThrow(() -> new BusinessRuleException("Emprunt introuvable (id " + loanId + ")."));
                if (loan.getReturnDate() != null) {
                    throw new BusinessRuleException("Ce livre a déjà été rendu le " + loan.getReturnDate() + ".");
                }
                LocalDate today = LocalDate.now();
                int penalty = computePenalty(loan.getDueDate(), today);

                if (!loanDao.markReturned(cnx, loanId, today, penalty)) {
                    throw new BusinessRuleException("Ce livre a déjà été rendu.");
                }
                if (!bookDao.incrementAvailableCopies(cnx, loan.getBookId())) {
                    throw new DaoException("Stock incohérent pour le livre " + loan.getBookId()
                            + " : retour annulé.");
                }
                cnx.commit();
                loan.setReturnDate(today);
                loan.setPenalty(penalty);
                return loan;
            } catch (Exception ex) {
                cnx.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new DaoException("Retour impossible", ex);
        }
    }

    /** Pénalité : 100 FCFA par jour de retard, 0 si le livre est rendu à temps. */
    public static int computePenalty(LocalDate dueDate, LocalDate returnDate) {
        long daysLate = Math.max(0, ChronoUnit.DAYS.between(dueDate, returnDate));
        return (int) (daysLate * PENALTY_PER_DAY);
    }

    public List<LoanDetail> findOpenLoans() {
        return loanDao.findOpen();
    }

    public List<LoanDetail> findOverdueLoans() {
        return loanDao.findOverdue();
    }

    public List<LoanDetail> findHistory(int studentId) {
        if (studentDao.findById(studentId).isEmpty()) {
            throw new BusinessRuleException("Étudiant introuvable (id " + studentId + ").");
        }
        return loanDao.findByStudentId(studentId);
    }

    // Les 3 règles du sujet, vérifiées dans la transaction (même Connection).
    // La ligne de l'étudiant est verrouillée : deux emprunts simultanés du même étudiant ne peuvent
    // pas dépasser ensemble la limite.
    private void checkBusinessRules(Connection cnx, int studentId, Book book) {
        Student student = studentDao.findByIdForUpdate(cnx, studentId)
                .orElseThrow(() -> new BusinessRuleException("Étudiant introuvable (id " + studentId + ")."));
        String name = student.getFirstName() + " " + student.getLastName();

        int overdue = loanDao.countOverdueByStudent(cnx, studentId);
        if (overdue > 0) {
            throw new BusinessRuleException(name + " a " + overdue + " emprunt(s) en retard : "
                    + "il doit d'abord rendre ses livres.");
        }
        int open = loanDao.countOpenByStudent(cnx, studentId);
        if (open >= MAX_OPEN_LOANS) {
            throw new BusinessRuleException(name + " a déjà " + open + " emprunts en cours (maximum "
                    + MAX_OPEN_LOANS + ").");
        }
        if (book.getAvailableCopies() < 1) {
            throw new BusinessRuleException("Aucun exemplaire disponible pour « " + book.getTitle() + " ».");
        }
    }
}
