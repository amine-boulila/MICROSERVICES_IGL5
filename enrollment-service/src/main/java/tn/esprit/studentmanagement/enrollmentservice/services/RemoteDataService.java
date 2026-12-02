package tn.esprit.studentmanagement.enrollmentservice.services;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.studentmanagement.enrollmentservice.clients.CourseClient;
import tn.esprit.studentmanagement.enrollmentservice.clients.StudentClient;
import tn.esprit.studentmanagement.enrollmentservice.dto.CourseDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.StudentDTO;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidReferenceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidRemoteResponseException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.RemoteServiceUnavailableException;

/**
 * Tous les appels distants (Feign) d'enrollment-service, protégés par Resilience4j.
 *
 * POURQUOI UNE CLASSE SÉPARÉE ? Les annotations Resilience4j passent par un PROXY Spring (AOP).
 * Un appel interne à la même classe (this.methode()) contourne le proxy : l'annotation serait
 * silencieusement ignorée. EnrollmentServiceImpl appelle donc ce bean de l'extérieur.
 *
 * ORDRE : Retry( CircuitBreaker( appel ) ).
 *  - Le fallback est placé sur @Retry (la couche EXTERNE) : s'il était sur @CircuitBreaker,
 *    l'exception serait "avalée" avant d'atteindre le Retry, qui ne réessaierait jamais.
 *  - Chaque tentative passe par le circuit breaker : 3 tentatives ratées = 3 échecs comptés.
 *
 * DEUX VARIANTES PAR DÉPENDANCE (même instance Resilience4j, donc mêmes statistiques) :
 *  - getXxx()            : pour les ÉCRITURES. Fallback = 503 clair (on n'invente jamais une vérification).
 *  - getXxxOrFallback()  : pour les LECTURES. Fallback = valeur "INDISPONIBLE" (réponse dégradée).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RemoteDataService {

    private final StudentClient studentClient;
    private final CourseClient courseClient;

    // ============================== STUDENT ==============================

    @Retry(name = "studentService", fallbackMethod = "studentUnavailable")
    @CircuitBreaker(name = "studentService")
    public StudentDTO getStudent(Long id) {
        return fetchStudent(id);
    }

    @Retry(name = "studentService", fallbackMethod = "studentPlaceholder")
    @CircuitBreaker(name = "studentService")
    public StudentDTO getStudentOrFallback(Long id) {
        return fetchStudent(id);
    }

    // ============================== COURSE ===============================

    @Retry(name = "courseService", fallbackMethod = "courseUnavailable")
    @CircuitBreaker(name = "courseService")
    public CourseDTO getCourse(Long id) {
        return fetchCourse(id);
    }

    @Retry(name = "courseService", fallbackMethod = "coursePlaceholder")
    @CircuitBreaker(name = "courseService")
    public CourseDTO getCourseOrFallback(Long id) {
        return fetchCourse(id);
    }

    // ===================== Appel + validation de la réponse =====================

    private StudentDTO fetchStudent(Long id) {
        log.debug("Appel student-service : étudiant {}", id);
        StudentDTO s = call(() -> studentClient.getStudentById(id), "L'étudiant " + id + " n'existe pas");
        // Défaillance "réponse incorrecte" : on ne fait pas confiance aveuglément au service distant
        if (s == null || !id.equals(s.idStudent()) || isBlank(s.email())) {
            throw new InvalidRemoteResponseException("Réponse incohérente de student-service pour l'étudiant " + id);
        }
        return s;
    }

    private CourseDTO fetchCourse(Long id) {
        log.debug("Appel course-service : cours {}", id);
        CourseDTO c = call(() -> courseClient.getCourseById(id), "Le cours " + id + " n'existe pas");
        if (c == null || !id.equals(c.idCourse()) || isBlank(c.code()) || c.credit() < 1) {
            throw new InvalidRemoteResponseException("Réponse incohérente de course-service pour le cours " + id);
        }
        return c;
    }

    /**
     * Seul le 404 est traduit ici (erreur MÉTIER, ni réessayée ni comptée comme panne).
     * Toutes les autres erreurs Feign remontent telles quelles pour que Retry et
     * CircuitBreaker les voient (connexion refusée, timeout, 5xx, aucune instance...).
     */
    private <T> T call(java.util.function.Supplier<T> remoteCall, String notFoundMessage) {
        try {
            return remoteCall.get();
        } catch (FeignException.NotFound e) {
            throw new InvalidReferenceException(notFoundMessage);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    // ============================== FALLBACKS ==============================
    // Signature = celle de la méthode protégée + un paramètre exception.
    // Resilience4j choisit le fallback dont le type d'exception est le PLUS PRÉCIS.

    /** Erreur métier (404) : ce n'est pas une panne, on la laisse remonter telle quelle (→ 400). */
    private StudentDTO studentUnavailable(Long id, InvalidReferenceException e) {
        throw e;
    }

    /** Écriture : panne réelle → 503 explicite. On n'invente JAMAIS l'existence d'un étudiant. */
    private StudentDTO studentUnavailable(Long id, Throwable t) {
        log.warn("Fallback student-service (étudiant {}) : {}", id, describe(t));
        throw new RemoteServiceUnavailableException(
                "student-service est indisponible, impossible de vérifier l'étudiant " + id, t);
    }

    private StudentDTO studentPlaceholder(Long id, InvalidReferenceException e) {
        throw e;
    }

    /** Lecture : panne réelle → valeur de remplacement, la réponse est dégradée mais utile. */
    private StudentDTO studentPlaceholder(Long id, Throwable t) {
        log.warn("Fallback student-service (étudiant {}) → réponse dégradée : {}", id, describe(t));
        return StudentDTO.unavailable(id);
    }

    private CourseDTO courseUnavailable(Long id, InvalidReferenceException e) {
        throw e;
    }

    private CourseDTO courseUnavailable(Long id, Throwable t) {
        log.warn("Fallback course-service (cours {}) : {}", id, describe(t));
        throw new RemoteServiceUnavailableException(
                "course-service est indisponible, impossible de vérifier le cours " + id, t);
    }

    private CourseDTO coursePlaceholder(Long id, InvalidReferenceException e) {
        throw e;
    }

    private CourseDTO coursePlaceholder(Long id, Throwable t) {
        log.warn("Fallback course-service (cours {}) → réponse dégradée : {}", id, describe(t));
        return CourseDTO.unavailable(id);
    }

    private static String describe(Throwable t) {
        return t.getClass().getSimpleName() + " - " + t.getMessage();
    }
}
