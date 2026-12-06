package sn.isi.biblio.model;

import java.time.LocalDate;

public class Loan {

    /** Durée de prêt imposée par le sujet. */
    public static final int LOAN_DAYS = 14;

    private int id;
    private int studentId;
    private int bookId;
    private LocalDate loanDate;
    private LocalDate dueDate;
    private LocalDate returnDate;   // null tant que le livre n'est pas rendu
    private int penalty;

    public Loan() {
    }

    /** Nouvel emprunt : emprunté aujourd'hui, retour prévu dans 14 jours. */
    public Loan(int studentId, int bookId) {
        this.studentId = studentId;
        this.bookId = bookId;
        this.loanDate = LocalDate.now();
        this.dueDate = loanDate.plusDays(LOAN_DAYS);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public int getBookId() {
        return bookId;
    }

    public void setBookId(int bookId) {
        this.bookId = bookId;
    }

    public LocalDate getLoanDate() {
        return loanDate;
    }

    public void setLoanDate(LocalDate loanDate) {
        this.loanDate = loanDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public int getPenalty() {
        return penalty;
    }

    public void setPenalty(int penalty) {
        this.penalty = penalty;
    }

    @Override
    public String toString() {
        return "Loan{id=" + id + ", studentId=" + studentId + ", bookId=" + bookId
                + ", loanDate=" + loanDate + ", dueDate=" + dueDate
                + ", returnDate=" + returnDate + ", penalty=" + penalty + "}";
    }
}
