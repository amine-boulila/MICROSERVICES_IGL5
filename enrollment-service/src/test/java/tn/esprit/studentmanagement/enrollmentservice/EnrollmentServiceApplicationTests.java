package tn.esprit.studentmanagement.enrollmentservice;

import feign.FeignException;
import feign.Request;
import feign.Response;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.esprit.studentmanagement.enrollmentservice.clients.CourseClient;
import tn.esprit.studentmanagement.enrollmentservice.clients.StudentClient;
import tn.esprit.studentmanagement.enrollmentservice.dto.CourseDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.StudentDTO;
import tn.esprit.studentmanagement.enrollmentservice.entities.Enrollment;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidReferenceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidStatusTransitionException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.RemoteServiceUnavailableException;
import tn.esprit.studentmanagement.enrollmentservice.repositories.EnrollmentRepository;
import tn.esprit.studentmanagement.enrollmentservice.services.IEnrollmentService;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** Tests du service (orchestration + persistance) avec les deux clients Feign simulés. */
@SpringBootTest
class EnrollmentServiceApplicationTests {

    @Autowired
    private IEnrollmentService enrollmentService;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @MockitoBean
    private StudentClient studentClient;

    @MockitoBean
    private CourseClient courseClient;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void setUp() {
        enrollmentRepository.deleteAll();
        // circuits partagés dans le contexte Spring : chaque test repart d'un circuit FERMÉ
        circuitBreakerRegistry.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        when(studentClient.getStudentById(1L)).thenReturn(new StudentDTO(1L, "Amine", "Ben Salah", "a@b.tn", 2L));
        when(studentClient.getStudentById(999L)).thenThrow(feignError(404));
        when(courseClient.getCourseById(10L)).thenReturn(new CourseDTO(10L, "Algorithmique", "CS101", 4));
        when(courseClient.getCourseById(11L)).thenReturn(new CourseDTO(11L, "Réseaux", "NET200", 3));
        when(courseClient.getCourseById(999L)).thenThrow(feignError(404));
        when(courseClient.getCourseById(500L)).thenThrow(feignError(503));
    }

    @Test
    void enrollCreatesAnActiveEnrollment() {
        Enrollment e = enrollmentService.enroll(1L, 10L);
        assertNotNull(e.getIdEnrollment());
        assertEquals(Status.ACTIVE, e.getStatus());
    }

    @Test
    void cannotEnrollTwiceInTheSameCourse() {
        enrollmentService.enroll(1L, 10L);
        assertThrows(DuplicateResourceException.class, () -> enrollmentService.enroll(1L, 10L));
    }

    @Test
    void unknownStudentOrCourseIsRejected() {
        assertThrows(InvalidReferenceException.class, () -> enrollmentService.enroll(999L, 10L));
        assertThrows(InvalidReferenceException.class, () -> enrollmentService.enroll(1L, 999L));
        assertEquals(0, enrollmentRepository.count());
    }

    @Test
    void courseServiceDownGives503() {
        assertThrows(RemoteServiceUnavailableException.class, () -> enrollmentService.enroll(1L, 500L));
    }

    @Test
    void gradeIsPersistedWithItsStatus() {
        Long id = enrollmentService.enroll(1L, 10L).getIdEnrollment();
        enrollmentService.assignGrade(id, 8);
        Enrollment reloaded = enrollmentService.getEnrollmentById(id);
        assertEquals(Status.FAILED, reloaded.getStatus());
        assertEquals(8, reloaded.getGrade());
    }

    @Test
    void cannotGradeAfterWithdraw() {
        Long id = enrollmentService.enroll(1L, 11L).getIdEnrollment();
        enrollmentService.withdraw(id);
        assertThrows(InvalidStatusTransitionException.class, () -> enrollmentService.assignGrade(id, 15));
    }

    @Test
    void detailsCombineThreeSources() {
        Long id = enrollmentService.enroll(1L, 10L).getIdEnrollment();
        EnrollmentDetailsDTO details = enrollmentService.getEnrollmentDetails(id);
        assertEquals("Amine", details.student().firstName());
        assertEquals("CS101", details.course().code());
    }

    private static FeignException feignError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/x", Map.of(), null, StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("call",
                Response.builder().status(status).reason("test").request(request).headers(Map.of()).build());
    }
}
