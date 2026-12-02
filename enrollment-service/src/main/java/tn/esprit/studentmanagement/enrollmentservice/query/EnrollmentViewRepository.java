package tn.esprit.studentmanagement.enrollmentservice.query;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;

import java.util.List;

public interface EnrollmentViewRepository extends JpaRepository<EnrollmentView, String> {

    List<EnrollmentView> findByStatus(Status status);

    List<EnrollmentView> findByStudentId(Long studentId);

    List<EnrollmentView> findByCourseId(Long courseId);
}
