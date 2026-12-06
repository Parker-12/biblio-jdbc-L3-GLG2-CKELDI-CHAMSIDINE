package sn.isi.biblio.ui;

import sn.isi.biblio.model.Book;
import sn.isi.biblio.service.AuthorService;
import sn.isi.biblio.service.BookService;
import sn.isi.biblio.service.BookService.Page;
import sn.isi.biblio.service.CategoryService;

import java.util.List;

public class BookMenu extends Menu {

    private final BookService bookService;
    private final CategoryService categoryService;
    private final AuthorService authorService;

    public BookMenu(Console console, BookService bookService, CategoryService categoryService,
                    AuthorService authorService) {
        super(console);
        this.bookService = bookService;
        this.categoryService = categoryService;
        this.authorService = authorService;
    }

    @Override
    protected String title() {
        return "LIVRES";
    }

    @Override
    protected List<String> options() {
        return List.of("Lister les livres (10 par page)", "Détail d'un livre", "Ajouter un livre",
                "Modifier un livre", "Supprimer un livre", "Rechercher un livre");
    }

    @Override
    protected void handle(int choice) {
        switch (choice) {
            case 1 -> listPaged();
            case 2 -> detail();
            case 3 -> add();
            case 4 -> update();
            case 5 -> delete();
            case 6 -> search();
            default -> console.error("Choix invalide.");
        }
    }

    /** Affichage partagé avec les autres menus. */
    static void printBooks(Console console, List<Book> books) {
        console.table(List.of("ID", "Titre", "Auteur", "Catégorie", "Dispo"),
                books.stream()
                        .map(b -> List.of(String.valueOf(b.getId()), b.getTitle(), b.getAuthorName(),
                                b.getCategoryLabel(), b.getAvailableCopies() + "/" + b.getTotalCopies()))
                        .toList());
    }

    private void listPaged() {
        int page = 1;
        while (true) {
            Page p = bookService.page(page, BookService.PAGE_SIZE);
            printBooks(console, p.items());
            console.println("Page " + p.page() + "/" + p.totalPages() + " - " + p.totalItems() + " livre(s)");
            String command = console.readLine("[s] suivante, [p] précédente, [Entrée] retour").toLowerCase();
            if (command.equals("s")) {
                page = p.page() + 1;
            } else if (command.equals("p")) {
                page = p.page() - 1;
            } else {
                return;
            }
        }
    }

    private void detail() {
        Book b = bookService.get(console.readInt("ID du livre"));
        console.println("");
        console.println("Titre        : " + b.getTitle());
        console.println("ISBN         : " + b.getIsbn());
        console.println("Auteur       : " + b.getAuthorName());
        console.println("Catégorie    : " + b.getCategoryLabel());
        console.println("Éditeur      : " + orDash(b.getPublisher()));
        console.println("Année        : " + orDash(b.getPublicationYear()));
        console.println("Pages        : " + orDash(b.getPageCount()));
        console.println("Exemplaires  : " + b.getAvailableCopies() + " disponible(s) sur " + b.getTotalCopies());
    }

    private static String orDash(Object value) {
        return value == null ? "-" : value.toString();
    }

    private void add() {
        Book b = new Book();
        b.setIsbn(console.readRequired("ISBN"));
        b.setTitle(console.readRequired("Titre"));
        b.setPublicationYear(console.readOptionalInt("Année de publication"));
        b.setPublisher(console.readOptional("Éditeur"));
        b.setPageCount(console.readOptionalInt("Nombre de pages"));
        b.setTotalCopies(console.readInt("Nombre d'exemplaires"));
        b.setCategoryId(chooseCategory());
        b.setAuthorId(chooseAuthor());
        Book saved = bookService.add(b);
        console.success("Livre ajouté (id " + saved.getId() + ") : « " + saved.getTitle() + " ».");
    }

    private void update() {
        Book b = bookService.get(console.readInt("ID du livre à modifier"));
        console.println("Entrée = garder la valeur actuelle.");
        b.setIsbn(console.readWithDefault("ISBN", b.getIsbn()));
        b.setTitle(console.readWithDefault("Titre", b.getTitle()));
        b.setPublicationYear(console.readIntWithDefault("Année", b.getPublicationYear()));
        b.setPublisher(console.readWithDefault("Éditeur", b.getPublisher()));
        b.setPageCount(console.readIntWithDefault("Pages", b.getPageCount()));
        Integer total = console.readIntWithDefault("Exemplaires (total)", b.getTotalCopies());
        b.setTotalCopies(total == null ? 0 : total);
        if (console.confirm("Changer la catégorie (actuelle : " + b.getCategoryLabel() + ") ?")) {
            b.setCategoryId(chooseCategory());
        }
        if (console.confirm("Changer l'auteur (actuel : " + b.getAuthorName() + ") ?")) {
            b.setAuthorId(chooseAuthor());
        }
        Book saved = bookService.update(b);
        console.success("Livre modifié : « " + saved.getTitle() + " » ("
                + saved.getAvailableCopies() + "/" + saved.getTotalCopies() + " disponibles).");
    }

    private void delete() {
        Book b = bookService.get(console.readInt("ID du livre à supprimer"));
        if (console.confirm("Supprimer « " + b.getTitle() + " » ?")) {
            bookService.delete(b.getId());
            console.success("Livre supprimé.");
        }
    }

    private void search() {
        console.println("Rechercher par : 1. Titre  2. ISBN  3. Auteur  4. Catégorie");
        List<Book> found = switch (console.readInt("Critère")) {
            case 1 -> bookService.searchByTitle(console.readRequired("Titre (ou partie du titre)"));
            case 2 -> bookService.searchByIsbn(console.readRequired("ISBN"));
            case 3 -> bookService.searchByAuthor(console.readRequired("Auteur (ou partie du nom)"));
            case 4 -> {
                showCategories();
                yield bookService.searchByCategory(console.readInt("ID de la catégorie"));
            }
            default -> {
                console.error("Critère invalide.");
                yield null;
            }
        };
        if (found != null) {
            printBooks(console, found);
            console.println(found.size() + " livre(s) trouvé(s).");
        }
    }

    private void showCategories() {
        console.table(List.of("ID", "Libellé", "Livres"),
                categoryService.listWithCounts().stream()
                        .map(c -> List.of(String.valueOf(c.category().getId()), c.category().getLabel(),
                                String.valueOf(c.bookCount())))
                        .toList());
    }

    private int chooseCategory() {
        showCategories();
        return console.readInt("ID de la catégorie");
    }

    private int chooseAuthor() {
        AuthorMenu.printAuthors(console, authorService.list());
        return console.readInt("ID de l'auteur");
    }
}
