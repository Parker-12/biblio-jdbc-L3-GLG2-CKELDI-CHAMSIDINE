package sn.isi.biblio;

import sn.isi.biblio.dao.AuthorDao;
import sn.isi.biblio.dao.AuthorDaoImpl;
import sn.isi.biblio.dao.BookDao;
import sn.isi.biblio.dao.BookDaoImpl;
import sn.isi.biblio.dao.StudentDao;
import sn.isi.biblio.dao.StudentDaoImpl;
import sn.isi.biblio.exception.DaoException;
import sn.isi.biblio.model.Author;
import sn.isi.biblio.model.Student;

/** Test provisoire des DAO (étape 4). Sera remplacé par le menu console à l'étape 6. */
public class Main {
    public static void main(String[] args) {
        AuthorDao authorDao = new AuthorDaoImpl();
        StudentDao studentDao = new StudentDaoImpl();
        BookDao bookDao = new BookDaoImpl();

        try {
            System.out.println("=== Auteurs (" + authorDao.findAll().size() + ") ===");
            authorDao.findAll().forEach(a -> System.out.println(
                    a.getId() + " " + a.getFirstName() + " " + a.getLastName()
                            + " (" + a.getNationality() + ") - " + authorDao.countBooks(a.getId()) + " livre(s)"));

            System.out.println("\n=== Recherche auteur 'DIOP' (partielle, insensible à la casse) ===");
            authorDao.findByName("DIOP").forEach(a -> {
                System.out.println(a);
                bookDao.findByAuthorId(a.getId()).forEach(b -> System.out.println("   - " + b.getTitle()));
            });

            System.out.println("\n=== CRUD auteur ===");
            Author a = authorDao.save(new Author("Test", "Auteur", "Sénégalaise"));
            System.out.println("Créé : " + a);
            a.setNationality("Malienne");
            System.out.println("Modifié : " + authorDao.update(a) + " -> "
                    + authorDao.findById(a.getId()).get().getNationality());
            System.out.println("Supprimé : " + authorDao.deleteById(a.getId()));

            System.out.println("\n=== Étudiants (" + studentDao.findAll().size() + ") ===");
            studentDao.findAll().stream().limit(5).forEach(System.out::println);

            System.out.println("\n=== Recherche étudiant par nom 'ba' ===");
            studentDao.findByName("ba").forEach(s -> System.out.println(s.getStudentNumber() + " " + s.getFirstName() + " " + s.getLastName()));

            String matricule = studentDao.findAll().get(0).getStudentNumber();
            System.out.println("\n=== Recherche par matricule " + matricule.toLowerCase() + " ===");
            System.out.println(studentDao.findByStudentNumber(matricule.toLowerCase()).orElse(null));

            System.out.println("\n=== CRUD étudiant ===");
            Student s = studentDao.save(new Student("TEST-001", "Test", "Etudiant", "test.etudiant@univ.sn", "Informatique", "L3"));
            System.out.println("Créé : " + s);
            s.setLevel("M1");
            System.out.println("Modifié : " + studentDao.update(s));
            System.out.println("Supprimé : " + studentDao.deleteById(s.getId()));

            System.out.println("\n=== Erreurs attendues ===");
            try {
                studentDao.save(new Student(matricule, "Dup", "Dup", "dup@univ.sn", "X", "L1"));
            } catch (DaoException e) {
                System.out.println("Matricule en double : " + e.getMessage());
            }
            try {
                studentDao.save(new Student("TEST-002", "Niv", "Niv", "niv@univ.sn", "X", "L9"));
            } catch (DaoException e) {
                System.out.println("Niveau invalide : " + e.getMessage());
            }
        } catch (DaoException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }
}
