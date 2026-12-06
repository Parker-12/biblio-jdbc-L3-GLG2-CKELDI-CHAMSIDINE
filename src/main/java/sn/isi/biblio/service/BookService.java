package sn.isi.biblio.service;

import sn.isi.biblio.dao.AuthorDao;
import sn.isi.biblio.dao.AuthorDaoImpl;
import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.BookDaoImpl;
import sn.isi.biblio.dao.CategoryDao;
import sn.isi.biblio.dao.CategoryDaoImpl;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.model.Book;

import java.time.Year;
import java.util.List;

public class BookService {

    public static final int PAGE_SIZE = 10;

    /** Une page de livres (pagination LIMIT/OFFSET). */
    public record Page(List<Book> items, int page, int totalPages, int totalItems) {
    }

    private final BookDao bookDao;
    private final CategoryDao categoryDao;
    private final AuthorDao authorDao;

    public BookService() {
        this(new BookDaoImpl(), new CategoryDaoImpl(), new AuthorDaoImpl());
    }

    public BookService(BookDao bookDao, CategoryDao categoryDao, AuthorDao authorDao) {
        this.bookDao = bookDao;
        this.categoryDao = categoryDao;
        this.authorDao = authorDao;
    }

    public Page page(int page, int size) {
        int total = bookDao.count();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) size));
        int safePage = Math.min(Math.max(page, 1), totalPages);
        return new Page(bookDao.findPage(safePage, size), safePage, totalPages, total);
    }

    /** Détail d'un livre : auteur et catégorie viennent de la même requête (JOIN). */
    public Book get(int id) {
        return bookDao.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Livre introuvable (id " + id + ")."));
    }

    /** Retrouve un livre par son identifiant (chiffres seulement) ou par son ISBN. */
    public Book resolve(String reference) {
        String ref = Validation.required(reference, "La référence du livre", 17);
        if (ref.matches("\\d{1,6}")) {
            return get(Integer.parseInt(ref));
        }
        return bookDao.findByIsbn(ref)
                .orElseThrow(() -> new BusinessRuleException("Aucun livre avec l'ISBN « " + ref + " »."));
    }

    public List<Book> searchByTitle(String keyword) {
        return bookDao.findByTitle(Validation.required(keyword, "Le mot-clé", 255));
    }

    public List<Book> searchByIsbn(String isbn) {
        return bookDao.findByIsbn(Validation.required(isbn, "L'ISBN", 17)).map(List::of).orElse(List.of());
    }

    public List<Book> searchByAuthor(String keyword) {
        return bookDao.findByAuthor(Validation.required(keyword, "Le mot-clé", 100));
    }

    public List<Book> searchByCategory(int categoryId) {
        categoryDao.findById(categoryId)
                .orElseThrow(() -> new BusinessRuleException("Catégorie introuvable (id " + categoryId + ")."));
        return bookDao.findByCategoryId(categoryId);
    }

    public Book add(Book book) {
        validate(book, null);
        if (book.getTotalCopies() < 1) {
            throw new BusinessRuleException("Le nombre d'exemplaires doit être d'au moins 1.");
        }
        return bookDao.save(book);
    }

    public Book update(Book book) {
        Book current = get(book.getId());
        validate(book, book.getId());
        int borrowed = current.getTotalCopies() - current.getAvailableCopies();
        if (book.getTotalCopies() < borrowed) {
            throw new BusinessRuleException("Impossible de passer à " + book.getTotalCopies()
                    + " exemplaire(s) : " + borrowed + " sont actuellement empruntés.");
        }
        bookDao.update(book);
        return get(book.getId());
    }

    /** Refuse la suppression d'un livre qui a un emprunt en cours. */
    public void delete(int id) {
        Book book = get(id);
        if (bookDao.hasOpenLoans(id)) {
            throw new BusinessRuleException("Suppression refusée : « " + book.getTitle()
                    + " » a un emprunt en cours.");
        }
        bookDao.deleteById(id);
    }

    private void validate(Book book, Integer selfId) {
        book.setIsbn(Validation.required(book.getIsbn(), "L'ISBN", 17));
        book.setTitle(Validation.required(book.getTitle(), "Le titre", 255));
        book.setPublisher(Validation.optional(book.getPublisher(), "L'éditeur", 150));

        Integer year = book.getPublicationYear();
        if (year != null && (year < 1000 || year > Year.now().getValue() + 1)) {
            throw new BusinessRuleException("L'année de publication « " + year + " » n'est pas valide.");
        }
        if (book.getPageCount() != null && book.getPageCount() <= 0) {
            throw new BusinessRuleException("Le nombre de pages doit être positif.");
        }
        if (book.getTotalCopies() < 0) {
            throw new BusinessRuleException("Le nombre d'exemplaires ne peut pas être négatif.");
        }
        categoryDao.findById(book.getCategoryId())
                .orElseThrow(() -> new BusinessRuleException("Catégorie introuvable (id " + book.getCategoryId() + ")."));
        authorDao.findById(book.getAuthorId())
                .orElseThrow(() -> new BusinessRuleException("Auteur introuvable (id " + book.getAuthorId() + ")."));
        bookDao.findByIsbn(book.getIsbn())
                .filter(other -> selfId == null || other.getId() != selfId)
                .ifPresent(other -> {
                    throw new BusinessRuleException("L'ISBN « " + other.getIsbn() + " » est déjà utilisé par « "
                            + other.getTitle() + " ».");
                });
    }
}
