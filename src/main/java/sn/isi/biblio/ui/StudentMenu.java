package sn.isi.biblio.ui;

import sn.isi.biblio.model.Student;
import sn.isi.biblio.service.StudentService;

import java.util.List;

public class StudentMenu extends Menu {

    private final StudentService service;

    public StudentMenu(Console console, StudentService service) {
        super(console);
        this.service = service;
    }

    @Override
    protected String title() {
        return "ÉTUDIANTS";
    }

    @Override
    protected List<String> options() {
        return List.of("Lister les étudiants", "Ajouter un étudiant", "Modifier un étudiant",
                "Supprimer un étudiant", "Rechercher (matricule ou nom)", "Historique des emprunts d'un étudiant");
    }

    @Override
    protected void handle(int choice) {
        switch (choice) {
            case 1 -> printStudents(service.list());
            case 2 -> add();
            case 3 -> update();
            case 4 -> delete();
            case 5 -> printStudents(service.search(console.readRequired("Matricule ou nom")));
            case 6 -> history();
            default -> console.error("Choix invalide.");
        }
    }

    private void printStudents(List<Student> students) {
        console.table(List.of("Matricule", "Nom", "Prénom", "Email", "Filière", "Niveau"),
                students.stream()
                        .map(s -> List.of(s.getStudentNumber(), s.getLastName(), s.getFirstName(), s.getEmail(),
                                s.getProgram() == null ? "" : s.getProgram(),
                                s.getLevel() == null ? "" : s.getLevel()))
                        .toList());
    }

    private void add() {
        Student s = new Student(console.readRequired("Matricule"), console.readRequired("Nom"),
                console.readRequired("Prénom"), console.readRequired("Email"),
                console.readOptional("Filière"), console.readRequired("Niveau (L1, L2, L3, M1, M2)"));
        Student saved = service.add(s);
        console.success("Étudiant ajouté : " + saved.getFirstName() + " " + saved.getLastName() + ".");
    }

    private void update() {
        Student s = service.getByNumber(console.readRequired("Matricule de l'étudiant à modifier"));
        console.println("Entrée = garder la valeur actuelle.");
        s.setStudentNumber(console.readWithDefault("Matricule", s.getStudentNumber()));
        s.setLastName(console.readWithDefault("Nom", s.getLastName()));
        s.setFirstName(console.readWithDefault("Prénom", s.getFirstName()));
        s.setEmail(console.readWithDefault("Email", s.getEmail()));
        s.setProgram(console.readWithDefault("Filière", s.getProgram()));
        s.setLevel(console.readWithDefault("Niveau", s.getLevel()));
        service.update(s);
        console.success("Étudiant modifié.");
    }

    private void delete() {
        Student s = service.getByNumber(console.readRequired("Matricule de l'étudiant à supprimer"));
        if (console.confirm("Supprimer " + s.getFirstName() + " " + s.getLastName() + " ?")) {
            service.delete(s.getId());
            console.success("Étudiant supprimé.");
        }
    }

    private void history() {
        Student s = service.getByNumber(console.readRequired("Matricule de l'étudiant"));
        console.println("Historique de " + s.getFirstName() + " " + s.getLastName() + " :");
        LoanMenu.printLoans(console, service.history(s.getId()));
    }
}
