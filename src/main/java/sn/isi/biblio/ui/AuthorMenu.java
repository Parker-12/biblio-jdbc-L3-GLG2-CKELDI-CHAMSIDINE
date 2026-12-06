package sn.isi.biblio.ui;

import sn.isi.biblio.model.Author;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.service.AuthorService;

import java.util.List;

public class AuthorMenu extends Menu {

    private final AuthorService service;

    public AuthorMenu(Console console, AuthorService service) {
        super(console);
        this.service = service;
    }

    @Override
    protected String title() {
        return "AUTEURS";
    }

    @Override
    protected List<String> options() {
        return List.of("Lister les auteurs", "Ajouter un auteur", "Modifier un auteur",
                "Supprimer un auteur", "Rechercher un auteur par nom", "Livres d'un auteur");
    }

    @Override
    protected void handle(int choice) {
        switch (choice) {
            case 1 -> show(service.list());
            case 2 -> add();
            case 3 -> update();
            case 4 -> delete();
            case 5 -> show(service.search(console.readRequired("Nom (ou partie du nom)")));
            case 6 -> books();
            default -> console.error("Choix invalide.");
        }
    }

    /** Affichage partagé avec les autres menus. */
    static void printAuthors(Console console, List<Author> authors) {
        console.table(List.of("ID", "Nom", "Prénom", "Nationalité"),
                authors.stream()
                        .map(a -> List.of(String.valueOf(a.getId()), a.getLastName(),
                                nullToEmpty(a.getFirstName()), nullToEmpty(a.getNationality())))
                        .toList());
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private void show(List<Author> authors) {
        printAuthors(console, authors);
    }

    private void add() {
        Author a = service.add(console.readRequired("Nom"), console.readOptional("Prénom"),
                console.readOptional("Nationalité"));
        console.success("Auteur ajouté (id " + a.getId() + ").");
    }

    private void update() {
        show(service.list());
        Author current = service.get(console.readInt("ID de l'auteur à modifier"));
        Author a = service.update(current.getId(),
                console.readWithDefault("Nom", current.getLastName()),
                console.readWithDefault("Prénom", current.getFirstName()),
                console.readWithDefault("Nationalité", current.getNationality()));
        console.success("Auteur modifié : " + a.getFirstName() + " " + a.getLastName() + ".");
    }

    private void delete() {
        show(service.list());
        Author a = service.get(console.readInt("ID de l'auteur à supprimer"));
        if (console.confirm("Supprimer " + a.getFirstName() + " " + a.getLastName() + " ?")) {
            service.delete(a.getId());
            console.success("Auteur supprimé.");
        }
    }

    private void books() {
        show(service.list());
        int id = console.readInt("ID de l'auteur");
        List<Book> books = service.booksOf(id);
        BookMenu.printBooks(console, books);
    }
}
