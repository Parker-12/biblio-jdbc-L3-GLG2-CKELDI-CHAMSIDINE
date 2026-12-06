package sn.isi.biblio.service;

import org.junit.jupiter.api.Test;
import sn.isi.biblio.dao.LoanDao;
import sn.isi.biblio.dao.StudentDao;
import sn.isi.biblio.exception.BusinessRuleException;
import sn.isi.biblio.model.Student;
import sn.isi.biblio.support.Stubs;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentServiceTest {

    private static Student valid() {
        return new Student("T001", "Diop", "Awa", "awa.diop@univ.sn", "Informatique", "L3");
    }

    private static StudentService service(StudentDao dao) {
        return new StudentService(dao, Stubs.of(LoanDao.class));
    }

    @Test
    void invalidEmailIsRefused() {
        Student s = valid();
        s.setEmail("pas-un-email");

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service(Stubs.of(StudentDao.class)).add(s));

        assertTrue(e.getMessage().contains("email"), e.getMessage());
    }

    @Test
    void unknownLevelIsRefused() {
        Student s = valid();
        s.setLevel("L9");

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service(Stubs.of(StudentDao.class)).add(s));

        assertTrue(e.getMessage().contains("niveau"), e.getMessage());
    }

    @Test
    void duplicateStudentNumberIsRefused() {
        Student other = valid();
        other.setId(99);
        StudentDao dao = Stubs.of(StudentDao.class, Map.of("findByStudentNumber", a -> Optional.of(other)));

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service(dao).add(valid()));

        assertTrue(e.getMessage().contains("déjà utilisé"), e.getMessage());
    }

    @Test
    void levelIsNormalizedToUpperCase() {
        Student s = valid();
        s.setLevel(" m1 ");
        StudentDao dao = Stubs.of(StudentDao.class, Map.of("save", a -> a[0]));

        Student saved = service(dao).add(s);

        assertEquals("M1", saved.getLevel());
    }

    @Test
    void studentWithLoanHistoryCannotBeDeleted() {
        Student s = valid();
        s.setId(5);
        StudentDao dao = Stubs.of(StudentDao.class, Map.of("findById", a -> Optional.of(s)));
        LoanDao loanDao = Stubs.of(LoanDao.class, Map.of(
                "findByStudentId", a -> java.util.List.of(new LoanDao.LoanDetail(null, "x", "y", 0))));

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> new StudentService(dao, loanDao).delete(5));

        assertTrue(e.getMessage().contains("historique"), e.getMessage());
    }
}
