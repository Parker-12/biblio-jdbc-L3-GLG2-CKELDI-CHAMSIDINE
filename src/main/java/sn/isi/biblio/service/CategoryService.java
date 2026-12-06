package sn.isi.biblio.service;

import sn.isi.biblio.dao.CategoryDao;
import sn.isi.biblio.dao.CategoryDao.CategoryCount;
import sn.isi.biblio.dao.CategoryDaoImpl;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.model.Category;

import java.util.List;

public class CategoryService {

    private final CategoryDao categoryDao;

    public CategoryService() {
        this(new CategoryDaoImpl());
    }

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = categoryDao;
    }

    public List<CategoryCount> listWithCounts() {
        return categoryDao.findAllWithBookCount();
    }

    public Category get(int id) {
        return categoryDao.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Catégorie introuvable (id " + id + ")."));
    }

    public Category add(String label) {
        String clean = Validation.required(label, "Le libellé", 100);
        checkLabelFree(clean, null);
        return categoryDao.save(new Category(clean));
    }

    public Category rename(int id, String label) {
        Category category = get(id);
        String clean = Validation.required(label, "Le libellé", 100);
        checkLabelFree(clean, id);
        category.setLabel(clean);
        categoryDao.update(category);
        return category;
    }

    /** Refuse la suppression d'une catégorie qui contient encore des livres. */
    public void delete(int id) {
        Category category = get(id);
        int books = categoryDao.countBooks(id);
        if (books > 0) {
            throw new BusinessRuleException("Suppression refusée : la catégorie « " + category.getLabel()
                    + " » contient encore " + books + " livre(s).");
        }
        categoryDao.deleteById(id);
    }

    private void checkLabelFree(String label, Integer selfId) {
        categoryDao.findByLabel(label)
                .filter(other -> selfId == null || other.getId() != selfId)
                .ifPresent(other -> {
                    throw new BusinessRuleException("La catégorie « " + other.getLabel() + " » existe déjà.");
                });
    }
}
