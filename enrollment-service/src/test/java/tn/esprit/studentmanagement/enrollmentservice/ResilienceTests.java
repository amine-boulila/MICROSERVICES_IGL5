package tn.esprit.studentmanagement.enrollmentservice;

import feign.FeignException;
import feign.Request;
import feign.Response;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.studentmanagement.enrollmentservice.clients.CourseClient;
import tn.esprit.studentmanagement.enrollmentservice.clients.StudentClient;
import tn.esprit.studentmanagement.enrollmentservice.dto.CourseDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.StudentDTO;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidReferenceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.RemoteServiceUnavailableException;
import tn.esprit.studentmanagement.enrollmentservice.repositories.EnrollmentRepository;
import tn.esprit.studentmanagement.enrollmentservice.services.IEnrollmentService;
import tn.esprit.studentmanagement.enrollmentservice.services.RemoteDataService;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Vérifie le COMPORTEMENT de Resilience4j : retry, circuit breaker, fallbacks, rate limiter. */
@SpringBootTest
@AutoConfigureMockMvc
class ResilienceTests {

    @Autowired private RemoteDataService remoteDataService;
    @Autowired private IEnrollmentService enrollmentService;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private CircuitBreakerRegistry circuitBreakerRegistry;
    @Autowired private RateLimiterRegistry rateLimiterRegistry;
    @Autowired private MockMvc mockMvc;

    @MockitoBean private StudentClient studentClient;
    @MockitoBean private CourseClient courseClient;

    @BeforeEach
    void setUp() {
        enrollmentRepository.deleteAll();
        // Chaque test repart d'un circuit FERMÉ (les registres sont partagés dans le contexte Spring)
        circuitBreakerRegistry.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        when(studentClient.getStudentById(1L)).thenReturn(new StudentDTO(1L, "Amine", "Ben Salah", "a@b.tn", 2L));
    }

    // ------------------------------- RETRY -------------------------------

    @Test
    void transientFailureIsRetriedThreeTimesThenFallbackGives503() {
        when(courseClient.getCourseById(10L)).thenThrow(feignError(503));

        assertThrows(RemoteServiceUnavailableException.class, () -> remoteDataService.getCourse(10L));
        verify(courseClient, times(3)).getCourseById(10L); // 3 tentatives au total
    }

    @Test
    void retrySucceedsIfServiceRecovers() {
        when(courseClient.getCourseById(10L))
                .thenThrow(feignError(503))                                // 1re tentative : panne
                .thenReturn(new CourseDTO(10L, "Algorithmique", "CS101", 4)); // 2e : OK

        assertEquals("CS101", remoteDataService.getCourse(10L).code());
        verify(courseClient, times(2)).getCourseById(10L);
    }

    @Test
    void notFoundIsNeitherRetriedNorTreatedAsAnOutage() {
        when(courseClient.getCourseById(999L)).thenThrow(feignError(404));

        assertThrows(InvalidReferenceException.class, () -> remoteDataService.getCourse(999L));
        verify(courseClient, times(1)).getCourseById(999L);                    // pas de retry
        assertEquals(0, circuitBreakerRegistry.circuitBreaker("courseService")
                .getMetrics().getNumberOfFailedCalls());                       // pas compté comme échec
    }

    @Test
    void corruptedResponseIsTreatedAsAFailure() {
        when(courseClient.getCourseById(10L)).thenReturn(new CourseDTO(1010L, null, "", -1));

        assertThrows(RemoteServiceUnavailableException.class, () -> remoteDataService.getCourse(10L));
        verify(courseClient, times(3)).getCourseById(10L);
    }

    // --------------------------- CIRCUIT BREAKER ---------------------------

    @Test
    void circuitOpensAfterRepeatedFailuresAndStopsCallingTheService() {
        when(courseClient.getCourseById(anyLong())).thenThrow(feignError(503));
        CircuitBreaker cb = circuitBreakerRegistry.circuitBreaker("courseService");

        // 2 requêtes × 3 tentatives = 6 échecs >= minimum de 5 appels, 100 % d'échecs >= 50 %
        assertThrows(RemoteServiceUnavailableException.class, () -> remoteDataService.getCourse(10L));
        assertThrows(RemoteServiceUnavailableException.class, () -> remoteDataService.getCourse(10L));
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());

        clearInvocations(courseClient);
        // Circuit OUVERT : réponse immédiate par le fallback, le service distant n'est PAS appelé
        assertThrows(RemoteServiceUnavailableException.class, () -> remoteDataService.getCourse(10L));
        verifyNoInteractions(courseClient);
    }

    @Test
    void studentCircuitIsIsolatedFromCourseCircuit() {
        when(courseClient.getCourseById(anyLong())).thenThrow(feignError(503));
        assertThrows(RemoteServiceUnavailableException.class, () -> remoteDataService.getCourse(10L));
        assertThrows(RemoteServiceUnavailableException.class, () -> remoteDataService.getCourse(10L));

        assertEquals(CircuitBreaker.State.OPEN, circuitBreakerRegistry.circuitBreaker("courseService").getState());
        assertEquals(CircuitBreaker.State.CLOSED, circuitBreakerRegistry.circuitBreaker("studentService").getState());
        assertEquals("Amine", remoteDataService.getStudent(1L).firstName()); // student-service toujours appelé
    }

    // ------------------------------ FALLBACKS ------------------------------

    @Test
    void detailsAreDegradedWhenCourseServiceIsDown() {
        when(courseClient.getCourseById(10L)).thenReturn(new CourseDTO(10L, "Algorithmique", "CS101", 4));
        Long id = enrollmentService.enroll(1L, 10L).getIdEnrollment();

        reset(courseClient);
        when(courseClient.getCourseById(10L)).thenThrow(feignError(503));

        EnrollmentDetailsDTO details = enrollmentService.getEnrollmentDetails(id);
        assertTrue(details.partial());
        assertEquals("Amine", details.student().firstName());   // l'étudiant est bien là
        assertTrue(details.course().isUnavailable());            // le cours est remplacé
    }

    @Test
    void enrollIsRefusedWith503WhenCourseServiceIsDown() {
        when(courseClient.getCourseById(10L)).thenThrow(feignError(503));

        assertThrows(RemoteServiceUnavailableException.class, () -> enrollmentService.enroll(1L, 10L));
        assertEquals(0, enrollmentRepository.count()); // aucune inscription "inventée"
    }

    // ----------------------------- RATE LIMITER -----------------------------

    @Test
    void sixthRequestInTheSameWindowIsRejectedWith429() throws Exception {
        // Seul test qui passe par le contrôleur : la fenêtre (60 s en test) est encore intacte
        assertEquals(5, rateLimiterRegistry.rateLimiter("enrollmentApi").getMetrics().getAvailablePermissions());

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(get("/enrollments")).andExpect(status().isOk());
        }
        mockMvc.perform(get("/enrollments")).andExpect(status().isTooManyRequests()); // 6e → 429
    }

    private static FeignException feignError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/x", Map.of(), null, StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("call",
                Response.builder().status(status).reason("test").request(request).headers(Map.of()).build());
    }
}
