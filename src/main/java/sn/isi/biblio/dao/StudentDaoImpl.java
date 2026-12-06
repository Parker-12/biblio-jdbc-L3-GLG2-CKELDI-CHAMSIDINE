package sn.isi.biblio.dao;

import sn.isi.biblio.config.DatabaseConnection;
import sn.isi.biblio.model.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentDaoImpl implements StudentDao {

    private static final String COLUMNS =
            "SELECT id, student_number, last_name, first_name, email, program, level FROM student ";
    private static final String INSERT =
            "INSERT INTO student (student_number, last_name, first_name, email, program, level) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE =
            "UPDATE student SET student_number = ?, last_name = ?, first_name = ?, email = ?, "
                    + "program = ?, level = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM student WHERE id = ?";

    private Student mapRow(ResultSet rs) throws SQLException {
        Student s = new Student(rs.getString("student_number"), rs.getString("last_name"),
                rs.getString("first_name"), rs.getString("email"),
                rs.getString("program"), rs.getString("level"));
        s.setId(rs.getInt("id"));
        return s;
    }

    private List<Student> queryList(String sql, String action, Object... params) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Student> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap(action, e);
        }
    }

    @Override
    public Student save(Student student) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, student.getStudentNumber());
            ps.setString(2, student.getLastName());
            ps.setString(3, student.getFirstName());
            ps.setString(4, student.getEmail());
            ps.setString(5, student.getProgram());
            ps.setString(6, student.getLevel());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    student.setId(keys.getInt(1));
                }
            }
            return student;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Ajout de l'étudiant", e);
        }
    }

    @Override
    public Optional<Student> findById(Integer id) {
        List<Student> list = queryList(COLUMNS + "WHERE id = ?", "Lecture de l'étudiant", id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Student> findAll() {
        return queryList(COLUMNS + "ORDER BY last_name, first_name, id", "Lecture des étudiants");
    }

    @Override
    public Optional<Student> findByStudentNumber(String studentNumber) {
        List<Student> list = queryList(COLUMNS + "WHERE LOWER(student_number) = LOWER(?)",
                "Recherche par matricule", studentNumber.trim());
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public Optional<Student> findByEmail(String email) {
        List<Student> list = queryList(COLUMNS + "WHERE LOWER(email) = LOWER(?)",
                "Recherche par email", email.trim());
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Student> findByName(String keyword) {
        String pattern = "%" + keyword.trim().toLowerCase() + "%";
        return queryList(COLUMNS
                        + "WHERE LOWER(CONCAT_WS(' ', first_name, last_name)) LIKE ? "
                        + "OR LOWER(CONCAT_WS(' ', last_name, first_name)) LIKE ? "
                        + "ORDER BY last_name, first_name, id",
                "Recherche par nom", pattern, pattern);
    }

    @Override
    public boolean update(Student student) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(UPDATE)) {
            ps.setString(1, student.getStudentNumber());
            ps.setString(2, student.getLastName());
            ps.setString(3, student.getFirstName());
            ps.setString(4, student.getEmail());
            ps.setString(5, student.getProgram());
            ps.setString(6, student.getLevel());
            ps.setInt(7, student.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Modification de l'étudiant", e);
        }
    }

    @Override
    public boolean deleteById(Integer id) {
        try (Connection cnx = DatabaseConnection.getConnection();
             PreparedStatement ps = cnx.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw SqlErrors.wrap("Suppression de l'étudiant", e);
        }
    }

    // Utilise la Connection de l'appelant (sa transaction) : elle n'est donc PAS fermée ici.
    @Override
    public Optional<Student> findByIdForUpdate(Connection cnx, int id) {
        try (PreparedStatement ps = cnx.prepareStatement(COLUMNS + "WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SqlErrors.wrap("Lecture de l'étudiant", e);
        }
    }
}
