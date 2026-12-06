package sn.isi.biblio.dao;

import sn.isi.biblio.model.Author;

import java.util.List;

public interface AuthorDao extends GenericDao<Author, Integer> {

    /** Recherche partielle, insensible à la casse, sur le nom ou le prénom. */
    List<Author> findByName(String keyword);

    /** Nombre de livres de l'auteur (sert à refuser sa suppression avec un message clair). */
    int countBooks(int authorId);
}
