package sn.isi.biblio.dao;

import sn.isi.biblio.model.Category;

import java.util.List;
import java.util.Optional;

public interface CategoryDao extends GenericDao<Category, Integer> {

    /** Une catégorie avec le nombre de livres qu'elle contient. */
    record CategoryCount(Category category, int bookCount) {
    }

    Optional<Category> findByLabel(String label);

    /** Toutes les catégories avec leur nombre de livres (une seule requête : LEFT JOIN + GROUP BY). */
    List<CategoryCount> findAllWithBookCount();

    int countBooks(int categoryId);
}
