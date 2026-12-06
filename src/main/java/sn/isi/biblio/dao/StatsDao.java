package sn.isi.biblio.dao;

import java.util.List;

/** Statistiques : tout est calculé par la base (GROUP BY, COUNT, JOIN), pas en Java. */
public interface StatsDao {

    record BookStat(int bookId, String title, String authorName, int loanCount) {
    }

    record CategoryStat(int categoryId, String label, int loanCount) {
    }

    record StudentStat(int studentId, String studentNumber, String studentName, int loanCount) {
    }

    /** Exemplaires empruntés / total, avec le pourcentage calculé en SQL. */
    record Occupancy(int totalCopies, int borrowedCopies, double ratePercent) {
    }

    /** Les {@code limit} livres les plus empruntés (tous les emprunts, rendus ou non). */
    List<BookStat> topBooks(int limit);

    /** Nombre d'emprunts par catégorie, y compris les catégories jamais empruntées (0). */
    List<CategoryStat> loansByCategory();

    /** Les {@code limit} étudiants qui ont fait le plus d'emprunts. */
    List<StudentStat> topStudents(int limit);

    Occupancy occupancy();
}
