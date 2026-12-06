package sn.isi.biblio;

import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.BookDaoImpl;
import sn.isi.biblio.dao.CategoryDao;
import sn.isi.biblio.dao.CategoryDaoImpl;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.model.Category;

/** Test provisoire des DAO (étape 3). Sera remplacé par le menu console à l'étape 6. */
public class Main {
    public static void main(String[] args) {
        CategoryDao categoryDao = new CategoryDaoImpl();
        BookDao bookDao = new BookDaoImpl();

        try {
            System.out.println("=== Catégories et nombre de livres ===");
            categoryDao.findAllWithBookCount()
                    .forEach(cc -> System.out.println(cc.category().getLabel() + " : " + cc.bookCount()));

            System.out.println("\n=== Détail du livre 1 (JOIN) ===");
            bookDao.findById(1).ifPresent(b -> System.out.println(
                    b.getTitle() + " | " + b.getAuthorName() + " | " + b.getCategoryLabel()
                            + " | " + b.getAvailableCopies() + "/" + b.getTotalCopies()));

            System.out.println("\n=== Recherche titre 'CLEAN' (insensible à la casse) ===");
            bookDao.findByTitle("CLEAN").forEach(b -> System.out.println(b.getTitle()));

            System.out.println("\n=== Recherche auteur 'ba' ===");
            bookDao.findByAuthor("ba").forEach(b -> System.out.println(b.getTitle() + " - " + b.getAuthorName()));

            System.out.println("\n=== Page 1 puis page 3 (10 par page) sur " + bookDao.count() + " livres ===");
            bookDao.findPage(1, 10).forEach(b -> System.out.println(b.getId() + " " + b.getTitle()));
            System.out.println("--- page 3 ---");
            bookDao.findPage(3, 10).forEach(b -> System.out.println(b.getId() + " " + b.getTitle()));

            System.out.println("\n=== Ajout / modification / suppression d'une catégorie ===");
            Category c = categoryDao.save(new Category("Test"));
            System.out.println("Créée : " + c);
            c.setLabel("Test modifié");
            System.out.println("Modifiée : " + categoryDao.update(c));
            System.out.println("Supprimée : " + categoryDao.deleteById(c.getId()));

            System.out.println("\n=== Doublon de libellé ===");
            try {
                categoryDao.save(new Category("Informatique"));
            } catch (DaoException e) {
                System.out.println("Refusé : " + e.getMessage());
            }
        } catch (DaoException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }
}
