package tn.esprit.studentmanagement.studentservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.studentmanagement.studentservice.entities.Student;

import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long> {

    // Remplace l'ancien Department.getStudents() (@OneToMany) du monolithe
    List<Student> findByDepartmentId(Long departmentId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdStudentNot(String email, Long idStudent);
}
