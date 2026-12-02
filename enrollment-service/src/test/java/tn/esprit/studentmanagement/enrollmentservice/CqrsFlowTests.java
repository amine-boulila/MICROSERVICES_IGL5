package tn.esprit.studentmanagement.enrollmentservice;

import feign.FeignException;
import feign.Request;
import feign.Response;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.esprit.studentmanagement.enrollmentservice.aggregate.EnrollmentErrorCode;
import tn.esprit.studentmanagement.enrollmentservice.clients.CourseClient;
import tn.esprit.studentmanagement.enrollmentservice.clients.StudentClient;
import tn.esprit.studentmanagement.enrollmentservice.commands.EnrollStudentCommand;
import tn.esprit.studentmanagement.enrollmentservice.dto.CourseDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EnrollmentDetailsDTO;
import tn.esprit.studentmanagement.enrollmentservice.dto.EventHistoryEntry;
import tn.esprit.studentmanagement.enrollmentservice.dto.StudentDTO;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidReferenceException;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.enrollmentservice.query.EnrollmentView;
import tn.esprit.studentmanagement.enrollmentservice.query.EnrollmentViewRepository;
import tn.esprit.studentmanagement.enrollmentservice.services.EnrollmentCommandService;
import tn.esprit.studentmanagement.enrollmentservice.services.EnrollmentQueryService;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Flux CQRS complet dans Spring : commande → aggregate → événement (event store JPA/H2)
 * → projection (vue enrollment_view) → requête. Clients Feign simulés.
 */
@SpringBootTest
class CqrsFlowTests {

    @Autowired private EnrollmentCommandService commandService;
    @Autowired private EnrollmentQueryService queryService;
    @Autowired private CommandGateway commandGateway;
    @Autowired private EnrollmentViewRepository viewRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private CircuitBreakerRegistry circuitBreakerRegistry;

    @MockitoBean private StudentClient studentClient;
    @MockitoBean private CourseClient courseClient;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM domain_event_entry");
        viewRepository.deleteAll();
        circuitBreakerRegistry.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        when(studentClient.getStudentById(1L)).thenReturn(new StudentDTO(1L, "Amine", "Ben Salah", "a@b.tn", 2L));
        when(studentClient.getStudentById(999L)).thenThrow(feignError(404));
        when(courseClient.getCourseById(10L)).thenReturn(new CourseDTO(10L, "Algorithmique", "CS101", 4));
        when(courseClient.getCourseById(11L)).thenReturn(new CourseDTO(11L, "Réseaux", "NET200", 3));
    }

    @Test
    void enrollThenReadTheProjection() {
        String id = commandService.enroll(1L, 10L);

        assertEquals("student-1-course-10", id);
        EnrollmentView view = queryService.findById(id);
        assertEquals(Status.ACTIVE, view.getStatus());
        assertEquals(1, queryService.findByStudent(1L).size());
    }

    @Test
    void gradeUpdatesTheProjection() {
        String id = commandService.enroll(1L, 10L);
        commandService.assignGrade(id, 14.5);

        EnrollmentView view = queryService.findById(id);
        assertEquals(Status.COMPLETED, view.getStatus());
        assertEquals(14.5, view.getGrade());
        assertEquals(1, queryService.findAll(Status.COMPLETED).size());
    }

    @Test
    void eventHistoryIsKeptInTheEventStore() {
        String id = commandService.enroll(1L, 10L);
        commandService.assignGrade(id, 8);

        List<EventHistoryEntry> history = queryService.history(id);
        assertEquals(List.of("EnrollmentCreatedEvent", "GradeAssignedEvent"),
                history.stream().map(EventHistoryEntry::type).toList());
        assertEquals(1, history.get(1).sequenceNumber());
    }

    @Test
    void duplicateEnrollmentIsRejected() {
        commandService.enroll(1L, 10L);
        assertThrows(DuplicateResourceException.class, () -> commandService.enroll(1L, 10L));
    }

    @Test
    void eventStoreItselfRejectsASecondAggregateWithTheSameId() {
        commandService.enroll(1L, 10L);
        viewRepository.deleteAll(); // on contourne le contrôle rapide : seule la garantie de l'event store reste

        assertThrows(Exception.class,
                () -> commandGateway.sendAndWait(new EnrollStudentCommand("student-1-course-10", 1L, 10L)));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM domain_event_entry WHERE aggregate_identifier = 'student-1-course-10'",
                Integer.class)); // toujours un seul événement de création
    }

    @Test
    void cannotGradeAfterWithdraw() {
        String id = commandService.enroll(1L, 11L);
        commandService.withdraw(id);

        CommandExecutionException ex = assertThrows(CommandExecutionException.class,
                () -> commandService.assignGrade(id, 15));
        assertEquals(EnrollmentErrorCode.INVALID_STATUS_TRANSITION, ex.getDetails().orElseThrow());
        assertEquals(Status.WITHDRAWN, queryService.findById(id).getStatus());
    }

    @Test
    void unknownStudentIsRejectedBeforeAnyCommand() {
        assertThrows(InvalidReferenceException.class, () -> commandService.enroll(999L, 10L));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM domain_event_entry", Integer.class));
    }

    @Test
    void commandOnUnknownEnrollmentGives404() {
        assertThrows(ResourceNotFoundException.class, () -> commandService.drop("student-7-course-7"));
    }

    @Test
    void detailsCombineTheProjectionAndBothServices() {
        String id = commandService.enroll(1L, 10L);
        EnrollmentDetailsDTO details = queryService.details(id);
        assertEquals("Amine", details.student().firstName());
        assertEquals("CS101", details.course().code());
        assertFalse(details.partial());
    }

    private static FeignException feignError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/x", Map.of(), null, StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("call",
                Response.builder().status(status).reason("test").request(request).headers(Map.of()).build());
    }
}
