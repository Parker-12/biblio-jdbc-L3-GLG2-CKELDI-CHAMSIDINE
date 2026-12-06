package sn.isi.biblio.service;

import sn.isi.biblio.dao.LoanDao;
import sn.isi.biblio.dao.LoanDao.LoanDetail;
import sn.isi.biblio.dao.LoanDaoImpl;
import sn.isi.biblio.dao.StudentDao;
import sn.isi.biblio.dao.StudentDaoImpl;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.model.Student;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentService {

    private static final List<String> LEVELS = List.of("L1", "L2", "L3", "M1", "M2");

    private final StudentDao studentDao;
    private final LoanDao loanDao;

    public StudentService() {
        this(new StudentDaoImpl(), new LoanDaoImpl());
    }

    public StudentService(StudentDao studentDao, LoanDao loanDao) {
        this.studentDao = studentDao;
        this.loanDao = loanDao;
    }

    public List<Student> list() {
        return studentDao.findAll();
    }

    public Student getByNumber(String studentNumber) {
        String number = Validation.required(studentNumber, "Le matricule", 20);
        return studentDao.findByStudentNumber(number)
                .orElseThrow(() -> new BusinessRuleException("Aucun étudiant avec le matricule « " + number + " »."));
    }

    /** Recherche par matricule (exact) ou par nom/prénom (partiel), sans doublon. */
    public List<Student> search(String keyword) {
        String key = Validation.required(keyword, "Le mot-clé", 100);
        List<Student> result = new ArrayList<>();
        studentDao.findByStudentNumber(key).ifPresent(result::add);
        for (Student s : studentDao.findByName(key)) {
            if (result.stream().noneMatch(r -> r.getId() == s.getId())) {
                result.add(s);
            }
        }
        return result;
    }

    public Student add(Student student) {
        validate(student, null);
        return studentDao.save(student);
    }

    public Student update(Student student) {
        validate(student, student.getId());
        studentDao.update(student);
        return student;
    }

    /** L'historique d'emprunts référence l'étudiant : on refuse la suppression avec un message clair. */
    public void delete(int id) {
        Student student = studentDao.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Étudiant introuvable (id " + id + ")."));
        int loans = loanDao.findByStudentId(id).size();
        if (loans > 0) {
            throw new BusinessRuleException("Suppression refusée : " + student.getFirstName() + " "
                    + student.getLastName() + " a " + loans + " emprunt(s) dans l'historique.");
        }
        studentDao.deleteById(id);
    }

    public List<LoanDetail> history(int studentId) {
        return loanDao.findByStudentId(studentId);
    }

    private void validate(Student s, Integer selfId) {
        s.setStudentNumber(Validation.required(s.getStudentNumber(), "Le matricule", 20));
        s.setLastName(Validation.required(s.getLastName(), "Le nom", 100));
        s.setFirstName(Validation.required(s.getFirstName(), "Le prénom", 100));
        s.setEmail(Validation.required(s.getEmail(), "L'email", 150));
        s.setProgram(Validation.optional(s.getProgram(), "La filière", 100));

        if (!s.getEmail().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessRuleException("L'email « " + s.getEmail() + " » n'est pas valide.");
        }
        String level = s.getLevel() == null ? "" : s.getLevel().trim().toUpperCase(Locale.ROOT);
        if (!LEVELS.contains(level)) {
            throw new BusinessRuleException("Le niveau doit être L1, L2, L3, M1 ou M2.");
        }
        s.setLevel(level);

        studentDao.findByStudentNumber(s.getStudentNumber())
                .filter(other -> selfId == null || other.getId() != selfId)
                .ifPresent(other -> {
                    throw new BusinessRuleException("Le matricule « " + other.getStudentNumber()
                            + " » est déjà utilisé par " + other.getFirstName() + " " + other.getLastName() + ".");
                });
        studentDao.findByEmail(s.getEmail())
                .filter(other -> selfId == null || other.getId() != selfId)
                .ifPresent(other -> {
                    throw new BusinessRuleException("L'email « " + other.getEmail() + " » est déjà utilisé.");
                });
    }
}
