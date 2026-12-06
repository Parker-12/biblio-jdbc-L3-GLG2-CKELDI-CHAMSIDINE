package sn.isi.biblio.ui;

import sn.isi.biblio.service.AuthorService;
import sn.isi.biblio.service.BookService;
import sn.isi.biblio.service.CategoryService;
import sn.isi.biblio.service.LoanService;
import sn.isi.biblio.service.StatsService;
import sn.isi.biblio.service.StudentService;

import java.util.List;

/** Menu principal : crée les services une seule fois et ouvre le module choisi. */
public class MainMenu extends Menu {

    private final CategoryMenu categoryMenu;
    private final AuthorMenu authorMenu;
    private final BookMenu bookMenu;
    private final StudentMenu studentMenu;
    private final LoanMenu loanMenu;
    private final StatsMenu statsMenu;

    public MainMenu(Console console) {
        super(console);
        CategoryService categoryService = new CategoryService();
        AuthorService authorService = new AuthorService();
        BookService bookService = new BookService();
        StudentService studentService = new StudentService();
        LoanService loanService = new LoanService();

        this.categoryMenu = new CategoryMenu(console, categoryService);
        this.authorMenu = new AuthorMenu(console, authorService);
        this.bookMenu = new BookMenu(console, bookService, categoryService, authorService);
        this.studentMenu = new StudentMenu(console, studentService);
        this.loanMenu = new LoanMenu(console, loanService, studentService, bookService);
        this.statsMenu = new StatsMenu(console, new StatsService());
    }

    @Override
    protected String title() {
        return "BIBLIOTHÈQUE UNIVERSITAIRE - MENU PRINCIPAL";
    }

    @Override
    protected List<String> options() {
        return List.of("Catégories", "Auteurs", "Livres", "Étudiants", "Emprunts", "Statistiques");
    }

    @Override
    protected String exitLabel() {
        return "Quitter";
    }

    @Override
    protected void handle(int choice) {
        switch (choice) {
            case 1 -> categoryMenu.run();
            case 2 -> authorMenu.run();
            case 3 -> bookMenu.run();
            case 4 -> studentMenu.run();
            case 5 -> loanMenu.run();
            case 6 -> statsMenu.run();
            default -> console.error("Choix invalide.");
        }
    }
}
