package sn.isi.biblio.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.dao.AuthorDao;
import sn.isi.biblio.dao.AuthorDaoImpl;
import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.BookDaoImpl;
import sn.isi.biblio.dao.CategoryDao;
import sn.isi.biblio.dao.CategoryDaoImpl;
import sn.isi.biblio.dao.LoanDao;
import sn.isi.biblio.dao.LoanDaoImpl;
import sn.isi.biblio.dao.StudentDao;
import sn.isi.biblio.dao.StudentDaoImpl;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Author;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.model.Category;
import sn.isi.biblio.model.Loan;
import sn.isi.biblio.model.Student;
import sn.isi.biblio.support.DbTestSupport;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests d'intégration : emprunts, retours, règles métier et ROLLBACK sur la vraie base.
 * Chaque test crée ses propres données (préfixe unique) et les supprime ensuite : data.sql n'est pas touché.
 * Si la base est injoignable, les tests sont ignorés au lieu d'échouer.
 */
class LoanServiceDbTest {

    private final CategoryDao categoryDao = new CategoryDaoImpl();
    private final AuthorDao authorDao = new AuthorDaoImpl();
    private final BookDao bookDao = new BookDaoImpl();
    private final StudentDao studentDao = new StudentDaoImpl();
    private final LoanDao loanDao = new LoanDaoImpl();
    private final LoanService service = new LoanService(loanDao, bookDao, studentDao);

    private Category category;
    private Author author;
    private final List<Book> books = new ArrayList<>();   // 4 livres d'1 exemplaire chacun
    private Student student;
    private Student other;

    @BeforeAll
    static void requireDatabase() {
        assumeTrue(DbTestSupport.available(),
                "Base de données injoignable : tests d'intégration ignorés");
    }

    @BeforeEach
    void createFixtures() {
        String id = String.valueOf(System.nanoTime() % 1_000_000_000_000L);
        category = categoryDao.save(new Category("TEST-" + id));
        author = authorDao.save(new Author("Test", "Auteur", "Test"));
        for (int i = 1; i <= 4; i++) {
            books.add(bookDao.save(new Book("T" + id + i, "Livre test " + i, 2020, "Editeur",
                    100, 1, category.getId(), author.getId())));
        }
        student = studentDao.save(new Student("T" + id, "Test", "Eleve", "t" + id + "@test.sn", "Info", "L3"));
        other = studentDao.save(new Student("U" + id, "Test", "Autre", "u" + id + "@test.sn", "Info", "L3"));
    }

    @AfterEach
    void cleanUp() {
        for (Student s : new Student[]{student, other}) {
            if (s != null) {
                loanDao.findByStudentId(s.getId()).forEach(d -> loanDao.deleteById(d.loan().getId()));
            }
        }
        books.forEach(b -> bookDao.deleteById(b.getId()));
        books.clear();
        if (student != null) {
            studentDao.deleteById(student.getId());
        }
        if (other != null) {
            studentDao.deleteById(other.getId());
        }
        if (author != null) {
            authorDao.deleteById(author.getId());
        }
        if (category != null) {
            categoryDao.deleteById(category.getId());
        }
    }

    private int stock(Book book) {
        return bookDao.findById(book.getId()).orElseThrow().getAvailableCopies();
    }

    private int loansOf(Student s) {
        return loanDao.findByStudentId(s.getId()).size();
    }

    /** Crée un emprunt déjà en cours, daté dans le passé, en gardant le stock cohérent. */
    private Loan createLoanDueDaysAgo(Student s, Book book, int daysOverdue) {
        Loan loan = new Loan(s.getId(), book.getId());
        loan.setLoanDate(LocalDate.now().minusDays(14L + daysOverdue));
        loan.setDueDate(LocalDate.now().minusDays(daysOverdue));
        loanDao.save(loan);
        try (Connection cnx = DatabaseConnection.getConnection()) {
            assertTrue(bookDao.decrementAvailableCopies(cnx, book.getId()));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return loan;
    }

    @Test
    void borrowThenReturnUpdatesLoanAndStock() {
        Book book = books.get(0);

        Loan loan = service.borrowBook(student.getId(), book.getId());

        assertTrue(loan.getId() > 0);
        assertEquals(LocalDate.now().plusDays(14), loan.getDueDate());
        assertEquals(0, stock(book), "le stock doit être décrémenté");

        Loan returned = service.returnBook(loan.getId());

        assertEquals(LocalDate.now(), returned.getReturnDate());
        assertEquals(0, returned.getPenalty());
        assertEquals(1, stock(book), "le stock doit être réincrémenté");
        assertNotNull(loanDao.findById(loan.getId()).orElseThrow().getReturnDate());
    }

    @Test
    void borrowIsRefusedWhenNoCopyIsLeft() {
        service.borrowBook(other.getId(), books.get(0).getId());   // prend le seul exemplaire

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service.borrowBook(student.getId(), books.get(0).getId()));

        assertTrue(e.getMessage().contains("exemplaire"), e.getMessage());
        assertEquals(0, loansOf(student), "aucun emprunt ne doit être créé");
        assertEquals(0, stock(books.get(0)));
    }

    @Test
    void fourthOpenLoanIsRefused() {
        service.borrowBook(student.getId(), books.get(0).getId());
        service.borrowBook(student.getId(), books.get(1).getId());
        service.borrowBook(student.getId(), books.get(2).getId());

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service.borrowBook(student.getId(), books.get(3).getId()));

        assertTrue(e.getMessage().contains("maximum"), e.getMessage());
        assertEquals(3, loansOf(student));
        assertEquals(1, stock(books.get(3)), "le livre refusé garde son stock");
    }

    @Test
    void borrowIsRefusedWhenStudentHasAnOverdueLoan() {
        createLoanDueDaysAgo(student, books.get(1), 5);

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service.borrowBook(student.getId(), books.get(0).getId()));

        assertTrue(e.getMessage().contains("retard"), e.getMessage());
        assertEquals(1, loansOf(student), "seul l'emprunt en retard existe");
        assertEquals(1, stock(books.get(0)));
    }

    /**
     * Test exigé par le sujet : la transaction est annulée (rollback).
     * Le stock « tombe en panne » APRÈS l'insertion de l'emprunt : sans rollback, l'emprunt resterait en base.
     */
    @Test
    void failedBorrowIsRolledBack() {
        BookDao failingBookDao = new BookDaoImpl() {
            @Override
            public boolean decrementAvailableCopies(Connection cnx, int bookId) {
                throw new DaoException("Panne simulée pendant la mise à jour du stock");
            }
        };
        LoanService brokenService = new LoanService(loanDao, failingBookDao, studentDao);
        Book book = books.get(0);

        assertThrows(DaoException.class, () -> brokenService.borrowBook(student.getId(), book.getId()));

        assertEquals(0, loansOf(student), "l'emprunt inséré doit avoir été annulé");
        assertEquals(1, stock(book), "le stock ne doit pas avoir changé");
    }

    @Test
    void returningTwiceIsRefusedAndDoesNotChangeTheStock() {
        Book book = books.get(0);
        Loan loan = service.borrowBook(student.getId(), book.getId());
        service.returnBook(loan.getId());

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service.returnBook(loan.getId()));

        assertTrue(e.getMessage().contains("déjà été rendu"), e.getMessage());
        assertEquals(1, stock(book), "le stock ne doit pas dépasser le total");
    }

    @Test
    void lateReturnCosts100PerDay() {
        Book book = books.get(0);
        Loan loan = createLoanDueDaysAgo(student, book, 3);

        Loan returned = service.returnBook(loan.getId());

        assertEquals(300, returned.getPenalty());
        assertEquals(300, loanDao.findById(loan.getId()).orElseThrow().getPenalty());
        assertEquals(1, stock(book));
    }

    @Test
    void overdueLoansAreListedWithTheirDaysLate() {
        createLoanDueDaysAgo(student, books.get(0), 4);

        var mine = service.findOverdueLoans().stream()
                .filter(d -> d.loan().getStudentId() == student.getId())
                .toList();

        assertEquals(1, mine.size());
        assertEquals(4, mine.get(0).daysLate());
        assertNull(mine.get(0).loan().getReturnDate());
    }
}
