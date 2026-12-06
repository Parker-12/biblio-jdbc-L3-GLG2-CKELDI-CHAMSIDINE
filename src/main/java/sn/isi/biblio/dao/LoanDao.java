package sn.isi.biblio.dao;

import sn.isi.biblio.model.Loan;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoanDao extends GenericDao<Loan, Integer> {

    /** Un emprunt avec le nom de l'étudiant, le titre du livre et le nombre de jours de retard. */
    record LoanDetail(Loan loan, String studentName, String bookTitle, int daysLate) {
    }

    /** INSERT dans la transaction de l'appelant : la Connection n'est pas fermée ici. */
    Loan save(Connection cnx, Loan loan);

    Optional<Loan> findById(Connection cnx, int id);

    /**
     * Enregistre le retour dans la transaction de l'appelant.
     * Renvoie false si l'emprunt n'existe pas ou a déjà été rendu (return_date IS NULL non vérifié).
     */
    boolean markReturned(Connection cnx, int loanId, LocalDate returnDate, int penalty);

    int countOpenByStudent(Connection cnx, int studentId);

    /** Emprunts en cours dont la date de retour prévue est dépassée. */
    int countOverdueByStudent(Connection cnx, int studentId);

    /** Emprunts en cours (return_date IS NULL), les plus urgents d'abord. */
    List<LoanDetail> findOpen();

    /** Emprunts en retard : en cours et due_date &lt; CURRENT_DATE. */
    List<LoanDetail> findOverdue();

    /** Historique complet d'un étudiant (rendus et en cours), du plus récent au plus ancien. */
    List<LoanDetail> findByStudentId(int studentId);
}
