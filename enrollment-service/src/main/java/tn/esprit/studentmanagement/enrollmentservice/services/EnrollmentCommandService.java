package tn.esprit.studentmanagement.enrollmentservice.services;

import lombok.RequiredArgsConstructor;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.stereotype.Service;
import tn.esprit.studentmanagement.enrollmentservice.aggregate.EnrollmentAggregate;
import tn.esprit.studentmanagement.enrollmentservice.commands.AssignGradeCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.DropEnrollmentCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.EnrollStudentCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.WithdrawEnrollmentCommand;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.enrollmentservice.query.EnrollmentViewRepository;

/**
 * CÔTÉ ÉCRITURE — préparation et envoi des commandes.
 *
 * L'aggregate doit rester PUR (règles métier seulement, aucun appel réseau) :
 * les vérifications qui demandent d'autres services (l'étudiant et le cours existent-ils ?)
 * se font ICI, AVANT d'envoyer la commande, via RemoteDataService (Feign + Resilience4j de l'étape 7).
 *
 * sendAndWait : attend que la commande soit traitée (événements enregistrés).
 * La vue de lecture, elle, sera mise à jour juste après (cohérence à terme).
 */
@Service
@RequiredArgsConstructor
public class EnrollmentCommandService {

    private final CommandGateway commandGateway;
    private final RemoteDataService remoteDataService;
    private final EnrollmentViewRepository viewRepository;

    public String enroll(Long studentId, Long courseId) {
        String enrollmentId = EnrollmentAggregate.idFor(studentId, courseId);
        // Contrôle rapide (message clair). La GARANTIE d'unicité vient de l'event store :
        // il refuse de créer deux fois le flux "student-X-course-Y".
        if (viewRepository.existsById(enrollmentId)) {
            throw new DuplicateResourceException(
                    "L'étudiant " + studentId + " est déjà inscrit au cours " + courseId);
        }
        remoteDataService.getStudent(studentId); // 400 si inexistant, 503 si student-service en panne
        remoteDataService.getCourse(courseId);   // 400 si inexistant, 503 si course-service en panne
        commandGateway.sendAndWait(new EnrollStudentCommand(enrollmentId, studentId, courseId));
        return enrollmentId;
    }

    public void assignGrade(String enrollmentId, double grade) {
        requireExists(enrollmentId);
        commandGateway.sendAndWait(new AssignGradeCommand(enrollmentId, grade));
    }

    public void drop(String enrollmentId) {
        requireExists(enrollmentId);
        commandGateway.sendAndWait(new DropEnrollmentCommand(enrollmentId));
    }

    public void withdraw(String enrollmentId) {
        requireExists(enrollmentId);
        commandGateway.sendAndWait(new WithdrawEnrollmentCommand(enrollmentId));
    }

    private void requireExists(String enrollmentId) {
        if (!viewRepository.existsById(enrollmentId)) {
            throw new ResourceNotFoundException("Inscription introuvable : id=" + enrollmentId);
        }
    }
}
