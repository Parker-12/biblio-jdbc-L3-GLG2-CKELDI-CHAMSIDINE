package sn.isi.biblio.ui;

import sn.isi.biblio.dao.LoanDao.LoanDetail;
import sn.isi.biblio.model.Book;
import sn.isi.biblio.model.Loan;
import sn.isi.biblio.model.Student;
import sn.isi.biblio.service.BookService;
import sn.isi.biblio.service.LoanService;
import sn.isi.biblio.service.StudentService;

import java.util.List;

public class LoanMenu extends Menu {

    private final LoanService loanService;
    private final StudentService studentService;
    private final BookService bookService;

    public LoanMenu(Console console, LoanService loanService, StudentService studentService,
                    BookService bookService) {
        super(console);
        this.loanService = loanService;
        this.studentService = studentService;
        this.bookService = bookService;
    }

    @Override
    protected String title() {
        return "EMPRUNTS";
    }

    @Override
    protected List<String> options() {
        return List.of("Enregistrer un emprunt", "Enregistrer un retour",
                "Emprunts en cours", "Emprunts en retard");
    }

    @Override
    protected void handle(int choice) {
        switch (choice) {
            case 1 -> borrow();
            case 2 -> giveBack();
            case 3 -> printLoans(console, loanService.findOpenLoans());
            case 4 -> printLoans(console, loanService.findOverdueLoans());
            default -> console.error("Choix invalide.");
        }
    }

    /** Affichage partagé avec l'historique d'un étudiant. */
    static void printLoans(Console console, List<LoanDetail> loans) {
        console.table(List.of("ID", "Étudiant", "Livre", "Emprunté", "Prévu", "Rendu", "Retard (j)", "Pénalité"),
                loans.stream()
                        .map(d -> List.of(String.valueOf(d.loan().getId()), d.studentName(), d.bookTitle(),
                                String.valueOf(d.loan().getLoanDate()), String.valueOf(d.loan().getDueDate()),
                                d.loan().getReturnDate() == null ? "-" : String.valueOf(d.loan().getReturnDate()),
                                String.valueOf(d.daysLate()),
                                d.loan().getPenalty() > 0 ? d.loan().getPenalty() + " FCFA" : "-"))
                        .toList());
    }

    private void borrow() {
        Student student = studentService.getByNumber(console.readRequired("Matricule de l'étudiant"));
        Book book = bookService.resolve(console.readRequired("Livre (ID ou ISBN)"));
        console.println(student.getFirstName() + " " + student.getLastName() + " emprunte « " + book.getTitle()
                + " » (" + book.getAvailableCopies() + " exemplaire(s) disponible(s)).");
        if (console.confirm("Confirmer l'emprunt ?")) {
            Loan loan = loanService.borrowBook(student.getId(), book.getId());
            console.success("Emprunt n°" + loan.getId() + " enregistré. Retour prévu le " + loan.getDueDate() + ".");
        }
    }

    private void giveBack() {
        printLoans(console, loanService.findOpenLoans());
        Loan loan = loanService.returnBook(console.readInt("ID de l'emprunt rendu"));
        String penalty = loan.getPenalty() > 0
                ? " Pénalité à régler : " + loan.getPenalty() + " FCFA."
                : " Aucune pénalité.";
        console.success("Retour enregistré le " + loan.getReturnDate() + "." + penalty);
    }
}
