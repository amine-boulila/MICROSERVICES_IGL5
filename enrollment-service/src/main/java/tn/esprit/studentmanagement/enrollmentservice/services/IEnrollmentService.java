package tn.esprit.studentmanagement.enrollmentservice.services;

import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.entities.Enrollment;

import java.util.List;

public interface IEnrollmentService {

    // ----- Lectures (futures "Queries" en CQRS) -----
    List<Enrollment> getAllEnrollments();

    Enrollment getEnrollmentById(Long id);

    List<Enrollment> getEnrollmentsByStudent(Long studentId);

    List<Enrollment> getEnrollmentsByCourse(Long courseId);

    EnrollmentDetailsDTO getEnrollmentDetails(Long id);

    // ----- Actions métier (futures "Commands" en CQRS) -----
    Enrollment enroll(Long studentId, Long courseId);

    Enrollment assignGrade(Long id, double grade);

    Enrollment drop(Long id);

    Enrollment withdraw(Long id);

    void deleteEnrollment(Long id);
}
