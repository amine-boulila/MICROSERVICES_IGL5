package tn.esprit.studentmanagement.enrollmentservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.studentmanagement.enrollmentservice.dto.CourseDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.StudentDTO;
import tn.esprit.studentmanagement.enrollmentservice.entities.Enrollment;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.enrollmentservice.repositories.EnrollmentRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EnrollmentServiceImpl implements IEnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    // Appels distants protégés par Resilience4j (bean séparé → les annotations passent par le proxy)
    private final RemoteDataService remoteDataService;

    // =========================== Lectures ===========================

    @Override
    public List<Enrollment> getAllEnrollments() {
        return enrollmentRepository.findAll();
    }

    @Override
    public Enrollment getEnrollmentById(Long id) {
        return enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inscription introuvable : id=" + id));
    }

    @Override
    public List<Enrollment> getEnrollmentsByStudent(Long studentId) {
        return enrollmentRepository.findByStudentId(studentId);
    }

    @Override
    public List<Enrollment> getEnrollmentsByCourse(Long courseId) {
        return enrollmentRepository.findByCourseId(courseId);
    }

    @Override
    public EnrollmentDetailsDTO getEnrollmentDetails(Long id) {
        Enrollment enrollment = getEnrollmentById(id);
        // LECTURE → variantes "OrFallback" : si un service est en panne, on renvoie une
        // réponse DÉGRADÉE (partial=true) plutôt qu'une erreur.
        StudentDTO student = remoteDataService.getStudentOrFallback(enrollment.getStudentId());
        CourseDTO course = remoteDataService.getCourseOrFallback(enrollment.getCourseId());
        return EnrollmentDetailsDTO.of(enrollment, student, course);
    }

    // ======================== Actions métier ========================
    // Le service orchestre (vérifications distantes, persistance) ;
    // les RÈGLES de transition sont dans l'entité Enrollment.

    @Override
    @Transactional
    public Enrollment enroll(Long studentId, Long courseId) {
        if (enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new DuplicateResourceException(
                    "L'étudiant " + studentId + " est déjà inscrit au cours " + courseId);
        }
        // ÉCRITURE → variantes strictes : en cas de panne, 503 explicite.
        // On n'enregistre JAMAIS une inscription sans avoir vérifié l'étudiant et le cours.
        remoteDataService.getStudent(studentId);
        remoteDataService.getCourse(courseId);
        return enrollmentRepository.save(Enrollment.create(studentId, courseId));
    }

    @Override
    @Transactional
    public Enrollment assignGrade(Long id, double grade) {
        Enrollment enrollment = getEnrollmentById(id);
        enrollment.assignGrade(grade); // règle métier dans l'entité
        return enrollmentRepository.save(enrollment);
    }

    @Override
    @Transactional
    public Enrollment drop(Long id) {
        Enrollment enrollment = getEnrollmentById(id);
        enrollment.drop();
        return enrollmentRepository.save(enrollment);
    }

    @Override
    @Transactional
    public Enrollment withdraw(Long id) {
        Enrollment enrollment = getEnrollmentById(id);
        enrollment.withdraw();
        return enrollmentRepository.save(enrollment);
    }

    @Override
    public void deleteEnrollment(Long id) {
        enrollmentRepository.delete(getEnrollmentById(id));
    }
}
