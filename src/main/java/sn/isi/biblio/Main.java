package sn.isi.biblio;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.BookDaoImpl;
import sn.isi.biblio.dao.LoanDao;
import sn.isi.biblio.dao.LoanDao.LoanDetail;
import sn.isi.biblio.dao.LoanDaoImpl;
import sn.isi.biblio.dao.StudentDaoImpl;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Loan;
import sn.isi.biblio.service.LoanService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Test provisoire des emprunts (étape 5), sur les données de data.sql.
 * Tout ce qui est créé ici est supprimé à la fin : la base retrouve son état de départ.
 * Sera remplacé par le menu console à l'étape 6.
 */
public class Main {

    private static final LoanDao loanDao = new LoanDaoImpl();
    private static final BookDao bookDao = new BookDaoImpl();
    private static final LoanService service = new LoanService();
    private static final List<Integer> created = new ArrayList<>();

    public static void main(String[] args) {
        try {
            int loansBefore = loanDao.findAll().size();

            System.out.println("=== Emprunts en cours ===");
            service.findOpenLoans().forEach(Main::print);

            System.out.println("\n=== Emprunts en retard ===");
            service.findOverdueLoans().forEach(Main::print);

            System.out.println("\n=== Historique de l'étudiant 12 ===");
            service.findHistory(12).forEach(Main::print);

            System.out.println("\n=== Règle : étudiant en retard (12 veut le livre 2) ===");
            tryBorrow(12, 2);

            System.out.println("\n=== Règle : 3 emprunts maximum (étudiant 6) ===");
            tryBorrow(6, 5);
            tryBorrow(6, 4);
            tryBorrow(6, 2);
            tryBorrow(6, 1);    // le 4e doit être refusé

            System.out.println("\n=== Règle : plus d'exemplaire (livre 2 : 2 exemplaires) ===");
            tryBorrow(7, 2);    // prend le dernier exemplaire
            tryBorrow(8, 2);    // refusé

            System.out.println("\n=== Rollback : le stock tombe en panne après l'insertion de l'emprunt ===");
            int openBefore = service.findOpenLoans().size();
            int stockBefore = bookDao.findById(5).get().getAvailableCopies();
            BookDao failing = new BookDaoImpl() {
                @Override
                public boolean decrementAvailableCopies(Connection cnx, int bookId) {
                    throw new DaoException("Panne simulée pendant la mise à jour du stock");
                }
            };
            try {
                new LoanService(loanDao, failing, new StudentDaoImpl()).borrowBook(9, 5);
            } catch (DaoException e) {
                System.out.println("Erreur reçue : " + e.getMessage());
            }
            System.out.println("Emprunts en cours : " + openBefore + " -> " + service.findOpenLoans().size()
                    + " (doit être identique)");
            System.out.println("Stock du livre 5 : " + stockBefore + " -> "
                    + bookDao.findById(5).get().getAvailableCopies() + " (doit être identique)");

            System.out.println("\n=== Retour d'un livre ===");
            Loan toReturn = loanDao.findAll().stream()
                    .filter(l -> created.contains(l.getId()) && l.getBookId() == 5).findFirst().get();
            int before = bookDao.findById(5).get().getAvailableCopies();
            Loan returned = service.returnBook(toReturn.getId());
            System.out.println("Rendu le " + returned.getReturnDate() + ", pénalité " + returned.getPenalty()
                    + " FCFA, stock du livre 5 : " + before + " -> " + bookDao.findById(5).get().getAvailableCopies());
            try {
                service.returnBook(toReturn.getId());
            } catch (BusinessRuleException e) {
                System.out.println("Deuxième retour refusé : " + e.getMessage());
            }

            System.out.println("\n=== Pénalité : retour d'un livre rendu avec 6 jours de retard ===");
            Loan old = new Loan(9, 5);
            old.setLoanDate(LocalDate.now().minusDays(20));
            old.setDueDate(LocalDate.now().minusDays(6));
            loanDao.save(old);
            created.add(old.getId());
            try (Connection cnx = DatabaseConnection.getConnection()) {
                bookDao.decrementAvailableCopies(cnx, 5);
            }
            Loan late = service.returnBook(old.getId());
            System.out.println("Pénalité : " + late.getPenalty() + " FCFA (6 jours x "
                    + LoanService.PENALTY_PER_DAY + ")");

            cleanUp(loansBefore);
        } catch (SQLException | RuntimeException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private static void tryBorrow(int studentId, int bookId) {
        try {
            Loan loan = service.borrowBook(studentId, bookId);
            created.add(loan.getId());
            System.out.println("OK       étudiant " + studentId + " / livre " + bookId
                    + " : emprunt " + loan.getId() + ", retour prévu le " + loan.getDueDate());
        } catch (BusinessRuleException e) {
            System.out.println("REFUSÉ   étudiant " + studentId + " / livre " + bookId + " : " + e.getMessage());
        }
    }

    private static void print(LoanDetail d) {
        System.out.println(d.loan().getId() + " | " + d.studentName() + " | " + d.bookTitle()
                + " | emprunté le " + d.loan().getLoanDate() + " | prévu le " + d.loan().getDueDate()
                + " | rendu : " + d.loan().getReturnDate()
                + (d.daysLate() > 0 ? " | " + d.daysLate() + " jour(s) de retard" : "")
                + (d.loan().getPenalty() > 0 ? " | pénalité " + d.loan().getPenalty() + " FCFA" : ""));
    }

    // Remet la base dans son état initial : rend les livres encore sortis, puis supprime les emprunts de test.
    private static void cleanUp(int loansBefore) {
        for (int id : created) {
            Loan l = loanDao.findById(id).orElse(null);
            if (l != null && l.getReturnDate() == null) {
                service.returnBook(id);
            }
        }
        created.forEach(loanDao::deleteById);
        System.out.println("\n=== Nettoyage : emprunts en base " + loansBefore + " -> " + loanDao.findAll().size()
                + " | stock livres 2/4/5 : " + bookDao.findById(2).get().getAvailableCopies() + "/"
                + bookDao.findById(4).get().getAvailableCopies() + "/"
                + bookDao.findById(5).get().getAvailableCopies() + " ===");
    }
}
