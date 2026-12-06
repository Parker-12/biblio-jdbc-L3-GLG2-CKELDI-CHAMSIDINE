package sn.isi.biblio.dao;

import sn.isi.biblio.model.Student;

import java.util.List;
import java.util.Optional;

public interface StudentDao extends GenericDao<Student, Integer> {

    /** Recherche exacte par matricule (insensible à la casse). */
    Optional<Student> findByStudentNumber(String studentNumber);

    Optional<Student> findByEmail(String email);

    /** Recherche partielle, insensible à la casse, sur le nom ou le prénom. */
    List<Student> findByName(String keyword);
}
