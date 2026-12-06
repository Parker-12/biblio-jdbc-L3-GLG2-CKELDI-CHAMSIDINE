package sn.isi.biblio.ui;

import sn.isi.biblio.model.Category;
import sn.isi.biblio.service.CategoryService;

import java.util.List;

public class CategoryMenu extends Menu {

    private final CategoryService service;

    public CategoryMenu(Console console, CategoryService service) {
        super(console);
        this.service = service;
    }

    @Override
    protected String title() {
        return "CATÉGORIES";
    }

    @Override
    protected List<String> options() {
        return List.of("Lister les catégories", "Ajouter une catégorie",
                "Modifier une catégorie", "Supprimer une catégorie");
    }

    @Override
    protected void handle(int choice) {
        switch (choice) {
            case 1 -> list();
            case 2 -> add();
            case 3 -> rename();
            case 4 -> delete();
            default -> console.error("Choix invalide.");
        }
    }

    private void list() {
        console.table(List.of("ID", "Libellé", "Livres"),
                service.listWithCounts().stream()
                        .map(c -> List.of(String.valueOf(c.category().getId()), c.category().getLabel(),
                                String.valueOf(c.bookCount())))
                        .toList());
    }

    private void add() {
        Category c = service.add(console.readRequired("Libellé"));
        console.success("Catégorie « " + c.getLabel() + " » ajoutée (id " + c.getId() + ").");
    }

    private void rename() {
        list();
        Category current = service.get(console.readInt("ID de la catégorie à modifier"));
        Category c = service.rename(current.getId(), console.readWithDefault("Libellé", current.getLabel()));
        console.success("Catégorie modifiée : « " + c.getLabel() + " ».");
    }

    private void delete() {
        list();
        Category c = service.get(console.readInt("ID de la catégorie à supprimer"));
        if (console.confirm("Supprimer « " + c.getLabel() + " » ?")) {
            service.delete(c.getId());
            console.success("Catégorie supprimée.");
        }
    }
}
