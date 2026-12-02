package tn.esprit.studentmanagement.courseservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.studentmanagement.courseservice.entities.Course;

import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {

    // Requêtes dérivées du nom de la méthode (Spring Data génère le SQL)
    Optional<Course> findByCode(String code);

    boolean existsByCode(String code);

    // Pour la mise à jour : le code est-il déjà pris par UN AUTRE cours ?
    boolean existsByCodeAndIdCourseNot(String code, Long idCourse);
}
