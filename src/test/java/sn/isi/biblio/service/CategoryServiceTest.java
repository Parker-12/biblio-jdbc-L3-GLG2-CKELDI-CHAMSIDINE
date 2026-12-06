package sn.isi.biblio.service;

import org.junit.jupiter.api.Test;
import sn.isi.biblio.dao.CategoryDao;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.model.Category;
import sn.isi.biblio.support.Stubs;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryServiceTest {

    @Test
    void deleteIsRefusedWhenCategoryStillHasBooks() {
        AtomicBoolean deleted = new AtomicBoolean();
        CategoryDao dao = Stubs.of(CategoryDao.class, Map.of(
                "findById", a -> Optional.of(new Category(1, "Informatique")),
                "countBooks", a -> 6,
                "deleteById", a -> {
                    deleted.set(true);
                    return true;
                }));

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> new CategoryService(dao).delete(1));

        assertTrue(e.getMessage().contains("6 livre"), e.getMessage());
        assertFalse(deleted.get(), "la catégorie ne doit pas être supprimée");
    }

    @Test
    void deleteWorksWhenCategoryIsEmpty() {
        AtomicBoolean deleted = new AtomicBoolean();
        CategoryDao dao = Stubs.of(CategoryDao.class, Map.of(
                "findById", a -> Optional.of(new Category(2, "Vide")),
                "countBooks", a -> 0,
                "deleteById", a -> {
                    deleted.set(true);
                    return true;
                }));

        new CategoryService(dao).delete(2);

        assertTrue(deleted.get());
    }

    @Test
    void duplicateLabelIsRefusedIgnoringCase() {
        CategoryDao dao = Stubs.of(CategoryDao.class, Map.of(
                "findByLabel", a -> Optional.of(new Category(1, "Informatique"))));

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> new CategoryService(dao).add("informatique"));

        assertTrue(e.getMessage().contains("existe déjà"), e.getMessage());
    }

    @Test
    void blankLabelIsRefused() {
        CategoryDao dao = Stubs.of(CategoryDao.class);

        assertThrows(BusinessRuleException.class, () -> new CategoryService(dao).add("   "));
    }

    @Test
    void labelIsTrimmedBeforeSaving() {
        CategoryDao dao = Stubs.of(CategoryDao.class, Map.of("save", a -> a[0]));

        Category saved = new CategoryService(dao).add("  Histoire  ");

        assertEquals("Histoire", saved.getLabel());
    }
}
