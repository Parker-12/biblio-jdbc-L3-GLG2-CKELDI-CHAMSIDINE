package sn.isi.biblio.service;

import org.junit.jupiter.api.Test;
import sn.isi.biblio.dao.AuthorDao;
import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.CategoryDao;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.model.Author;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.model.Category;
import sn.isi.biblio.service.BookService.Page;
import sn.isi.biblio.support.Stubs;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookServiceTest {

    private final CategoryDao categoryDao = Stubs.of(CategoryDao.class,
            Map.of("findById", a -> Optional.of(new Category(1, "Informatique"))));
    private final AuthorDao authorDao = Stubs.of(AuthorDao.class,
            Map.of("findById", a -> Optional.of(new Author(1, "Martin", "Robert", "Américaine"))));

    private BookService service(BookDao bookDao) {
        return new BookService(bookDao, categoryDao, authorDao);
    }

    private static Book valid() {
        return new Book("978-0-0000-0001-0", "Clean Code", 2008, "Prentice Hall", 464, 3, 1, 1);
    }

    @Test
    void futureYearIsRefused() {
        Book b = valid();
        b.setPublicationYear(3000);

        assertThrows(BusinessRuleException.class, () -> service(Stubs.of(BookDao.class)).add(b));
    }

    @Test
    void zeroPagesIsRefused() {
        Book b = valid();
        b.setPageCount(0);

        assertThrows(BusinessRuleException.class, () -> service(Stubs.of(BookDao.class)).add(b));
    }

    @Test
    void newBookNeedsAtLeastOneCopy() {
        Book b = valid();
        b.setTotalCopies(0);

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service(Stubs.of(BookDao.class)).add(b));

        assertTrue(e.getMessage().contains("au moins 1"), e.getMessage());
    }

    @Test
    void duplicateIsbnIsRefused() {
        Book existing = valid();
        existing.setId(5);
        BookDao dao = Stubs.of(BookDao.class, Map.of("findByIsbn", a -> Optional.of(existing)));

        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> service(dao).add(valid()));

        assertTrue(e.getMessage().contains("déjà utilisé"), e.getMessage());
    }

    @Test
    void cannotReduceTotalBelowBorrowedCopies() {
        Book current = valid();
        current.setId(7);
        current.setTotalCopies(4);
        current.setAvailableCopies(1);      // 3 exemplaires sont sortis
        BookDao dao = Stubs.of(BookDao.class, Map.of("findById", a -> Optional.of(current)));

        Book update = valid();
        update.setId(7);
        update.setTotalCopies(2);

        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> service(dao).update(update));

        assertTrue(e.getMessage().contains("empruntés"), e.getMessage());
    }

    @Test
    void deleteIsRefusedWhenALoanIsOpen() {
        Book current = valid();
        current.setId(7);
        AtomicBoolean deleted = new AtomicBoolean();
        BookDao dao = Stubs.of(BookDao.class, Map.of(
                "findById", a -> Optional.of(current),
                "hasOpenLoans", a -> true,
                "deleteById", a -> {
                    deleted.set(true);
                    return true;
                }));

        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> service(dao).delete(7));

        assertTrue(e.getMessage().contains("emprunt en cours"), e.getMessage());
        assertFalse(deleted.get(), "le livre ne doit pas être supprimé");
    }

    @Test
    void paginationComputesPagesAndClampsTheRequestedPage() {
        BookDao dao = Stubs.of(BookDao.class, Map.of("count", a -> 25));

        Page first = service(dao).page(1, 10);
        Page tooFar = service(dao).page(99, 10);
        Page tooLow = service(dao).page(-4, 10);

        assertEquals(3, first.totalPages());
        assertEquals(25, first.totalItems());
        assertEquals(3, tooFar.page());
        assertEquals(1, tooLow.page());
    }

    @Test
    void resolveTreatsDigitsAsIdAndAnythingElseAsIsbn() {
        Book byId = valid();
        byId.setId(12);
        Book byIsbn = valid();
        byIsbn.setId(34);
        BookDao dao = Stubs.of(BookDao.class, Map.of(
                "findById", a -> Optional.of(byId),
                "findByIsbn", a -> Optional.of(byIsbn)));

        assertEquals(12, service(dao).resolve("12").getId());
        assertEquals(34, service(dao).resolve("978-0-0000-0001-0").getId());
    }
}
