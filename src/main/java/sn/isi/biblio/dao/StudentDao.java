package sn.isi.biblio.dao;

import sn.isi.biblio.model.Student;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface StudentDao extends GenericDao<Student, Integer> {

    /** Recherche exacte par matricule (insensible à la casse). */
    Optional<Student> findByStudentNumber(String studentNumber);

    Optional<Student> findByEmail(String email);

    /** Recherche partielle, insensible à la casse, sur le nom ou le prénom. */
    List<Student> findByName(String keyword);

    /**
     * Lit l'étudiant en verrouillant sa ligne (SELECT ... FOR UPDATE) jusqu'à la fin de la transaction
     * de l'appelant : deux emprunts simultanés du même étudiant sont ainsi exécutés l'un après l'autre.
     */
    Optional<Student> findByIdForUpdate(Connection cnx, int id);
}
