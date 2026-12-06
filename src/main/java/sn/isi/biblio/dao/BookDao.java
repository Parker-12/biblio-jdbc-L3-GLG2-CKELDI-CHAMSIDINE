package sn.isi.biblio.dao;

import sn.isi.biblio.model.Book;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

/**
 * Toutes les méthodes de lecture renvoient des livres avec authorName et categoryLabel
 * remplis, grâce à un JOIN (une seule requête par appel).
 */
public interface BookDao extends GenericDao<Book, Integer> {

    Optional<Book> findByIsbn(String isbn);

    /** Recherche partielle, insensible à la casse. */
    List<Book> findByTitle(String keyword);

    /** Recherche partielle sur le nom ou le prénom de l'auteur. */
    List<Book> findByAuthor(String keyword);

    List<Book> findByAuthorId(int authorId);

    List<Book> findByCategoryId(int categoryId);

    /** Pagination LIMIT/OFFSET : page numérotée à partir de 1. */
    List<Book> findPage(int page, int size);

    int count();

    /** true si au moins un emprunt de ce livre est en cours (return_date IS NULL). */
    boolean hasOpenLoans(int bookId);

    /**
     * Décrémente le stock disponible dans la transaction de l'appelant.
     * Renvoie false (sans rien modifier) s'il ne reste aucun exemplaire.
     */
    boolean decrementAvailableCopies(Connection cnx, int bookId);

    /** Réincrémente le stock disponible (jamais au-delà du total) dans la transaction de l'appelant. */
    boolean incrementAvailableCopies(Connection cnx, int bookId);
}
