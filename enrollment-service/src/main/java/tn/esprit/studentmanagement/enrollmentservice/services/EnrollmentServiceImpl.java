package tn.esprit.studentmanagement.enrollmentservice.services;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.studentmanagement.enrollmentservice.clients.CourseClient;
import tn.esprit.studentmanagement.enrollmentservice.clients.StudentClient;
import tn.esprit.studentmanagement.enrollmentservice.dto.CourseDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.StudentDTO;
import tn.esprit.studentmanagement.enrollmentservice.entities.Enrollment;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidReferenceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.RemoteServiceUnavailableException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.enrollmentservice.repositories.EnrollmentRepository;

import java.util.List;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentServiceImpl implements IEnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentClient studentClient;
    private final CourseClient courseClient;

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
        StudentDTO student = fetchStudent(enrollment.getStudentId()); // appel distant n°1
        CourseDTO course = fetchCourse(enrollment.getCourseId());     // appel distant n°2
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
        fetchStudent(studentId); // l'étudiant existe-t-il ? (student-service)
        fetchCourse(courseId);   // le cours existe-t-il ?   (course-service)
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

    // ===================== Appels distants (Feign) =====================

    private StudentDTO fetchStudent(Long studentId) {
        return callRemote("student-service", "L'étudiant " + studentId + " n'existe pas",
                () -> studentClient.getStudentById(studentId));
    }

    private CourseDTO fetchCourse(Long courseId) {
        return callRemote("course-service", "Le cours " + courseId + " n'existe pas",
                () -> courseClient.getCourseById(courseId));
    }

    /**
     * Traduction commune des erreurs Feign :
     *  - 404 distant              → InvalidReferenceException (400) : l'identifiant fourni est faux
     *  - toute autre erreur Feign → RemoteServiceUnavailableException (503)
     * (À l'étape 7, Resilience4j viendra se placer autour de ces appels.)
     */
    private <T> T callRemote(String serviceName, String notFoundMessage, Supplier<T> call) {
        try {
            return call.get();
        } catch (FeignException.NotFound e) {
            throw new InvalidReferenceException(notFoundMessage);
        } catch (FeignException e) {
            log.error("Appel à {} échoué (status={}) : {}", serviceName, e.status(), e.getMessage());
            throw new RemoteServiceUnavailableException(
                    serviceName + " est indisponible, réessayez plus tard", e);
        }
    }
}
