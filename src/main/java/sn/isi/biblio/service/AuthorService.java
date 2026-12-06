package sn.isi.biblio.service;

import sn.isi.biblio.dao.AuthorDao;
import sn.isi.biblio.dao.AuthorDaoImpl;
import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.BookDaoImpl;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.model.Author;
import sn.isi.biblio.model.Book;

import java.util.List;

public class AuthorService {

    private final AuthorDao authorDao;
    private final BookDao bookDao;

    public AuthorService() {
        this(new AuthorDaoImpl(), new BookDaoImpl());
    }

    public AuthorService(AuthorDao authorDao, BookDao bookDao) {
        this.authorDao = authorDao;
        this.bookDao = bookDao;
    }

    public List<Author> list() {
        return authorDao.findAll();
    }

    public Author get(int id) {
        return authorDao.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Auteur introuvable (id " + id + ")."));
    }

    public List<Author> search(String keyword) {
        return authorDao.findByName(Validation.required(keyword, "Le mot-clé", 100));
    }

    public List<Book> booksOf(int authorId) {
        get(authorId);
        return bookDao.findByAuthorId(authorId);
    }

    public Author add(String lastName, String firstName, String nationality) {
        return authorDao.save(build(new Author(), lastName, firstName, nationality));
    }

    public Author update(int id, String lastName, String firstName, String nationality) {
        Author author = build(get(id), lastName, firstName, nationality);
        authorDao.update(author);
        return author;
    }

    /** Refuse la suppression d'un auteur qui a encore des livres. */
    public void delete(int id) {
        Author author = get(id);
        int books = authorDao.countBooks(id);
        if (books > 0) {
            throw new BusinessRuleException("Suppression refusée : " + author.getFirstName() + " "
                    + author.getLastName() + " a encore " + books + " livre(s).");
        }
        authorDao.deleteById(id);
    }

    private Author build(Author author, String lastName, String firstName, String nationality) {
        author.setLastName(Validation.required(lastName, "Le nom", 100));
        author.setFirstName(Validation.optional(firstName, "Le prénom", 100));
        author.setNationality(Validation.optional(nationality, "La nationalité", 60));
        return author;
    }
}
