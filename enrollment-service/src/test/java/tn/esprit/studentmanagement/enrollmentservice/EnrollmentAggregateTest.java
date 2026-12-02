package tn.esprit.studentmanagement.enrollmentservice;

import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.studentmanagement.enrollmentservice.aggregate.EnrollmentAggregate;
import tn.esprit.studentmanagement.enrollmentservice.aggregate.EnrollmentErrorCode;
import tn.esprit.studentmanagement.enrollmentservice.commands.AssignGradeCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.DropEnrollmentCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.EnrollStudentCommand;
import tn.esprit.studentmanagement.enrollmentservice.commands.WithdrawEnrollmentCommand;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentCreatedEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentDroppedEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.EnrollmentWithdrawnEvent;
import tn.esprit.studentmanagement.enrollmentservice.events.GradeAssignedEvent;

import java.time.LocalDate;

/**
 * Tests de la MACHINE À ÉTATS de l'aggregate, avec les fixtures Axon (sans Spring, sans base) :
 *   given(événements passés) → when(commande) → expect(événements produits ou erreur)
 * Ce sont les 8 cas de l'étape 6, réécrits dans le langage de l'Event Sourcing.
 */
class EnrollmentAggregateTest {

    private static final String ID = EnrollmentAggregate.idFor(1L, 2L);
    private static final EnrollmentCreatedEvent CREATED =
            new EnrollmentCreatedEvent(ID, 1L, 2L, LocalDate.now(), Status.ACTIVE);

    private FixtureConfiguration<EnrollmentAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(EnrollmentAggregate.class);
    }

    @Test
    void enrollCreatesAnActiveEnrollmentDatedToday() {
        fixture.givenNoPriorActivity()
                .when(new EnrollStudentCommand(ID, 1L, 2L))
                .expectSuccessfulHandlerExecution()
                .expectEvents(CREATED);
    }

    @Test
    void identifierIsDerivedFromStudentAndCourse() {
        org.junit.jupiter.api.Assertions.assertEquals("student-1-course-2", ID);
    }

    @Test
    void passingGradeCompletesTheEnrollment() {
        fixture.given(CREATED)
                .when(new AssignGradeCommand(ID, 14.5))
                .expectEvents(new GradeAssignedEvent(ID, 14.5, Status.COMPLETED));
    }

    @Test
    void gradeExactlyTenCompletes() {
        fixture.given(CREATED)
                .when(new AssignGradeCommand(ID, 10))
                .expectEvents(new GradeAssignedEvent(ID, 10, Status.COMPLETED));
    }

    @Test
    void failingGradeFailsTheEnrollment() {
        fixture.given(CREATED)
                .when(new AssignGradeCommand(ID, 8))
                .expectEvents(new GradeAssignedEvent(ID, 8, Status.FAILED));
    }

    @Test
    void gradeOutOfRangeIsRejectedWithoutEvent() {
        fixture.given(CREATED)
                .when(new AssignGradeCommand(ID, 21))
                .expectNoEvents()
                .expectException(CommandExecutionException.class)
                .expectExceptionDetails(EnrollmentErrorCode.INVALID_GRADE);
    }

    @Test
    void cannotGradeAWithdrawnEnrollment() {
        fixture.given(CREATED, new EnrollmentWithdrawnEvent(ID))
                .when(new AssignGradeCommand(ID, 15))
                .expectNoEvents()
                .expectException(CommandExecutionException.class)
                .expectExceptionDetails(EnrollmentErrorCode.INVALID_STATUS_TRANSITION);
    }

    @Test
    void cannotDropACompletedEnrollment() {
        fixture.given(CREATED, new GradeAssignedEvent(ID, 12, Status.COMPLETED))
                .when(new DropEnrollmentCommand(ID))
                .expectNoEvents()
                .expectExceptionDetails(EnrollmentErrorCode.INVALID_STATUS_TRANSITION);
    }

    @Test
    void cannotGradeTwice() {
        fixture.given(CREATED, new GradeAssignedEvent(ID, 12, Status.COMPLETED))
                .when(new AssignGradeCommand(ID, 16))
                .expectNoEvents()
                .expectExceptionDetails(EnrollmentErrorCode.INVALID_STATUS_TRANSITION);
    }

    @Test
    void dropAndWithdrawFromActive() {
        fixture.given(CREATED).when(new DropEnrollmentCommand(ID)).expectEvents(new EnrollmentDroppedEvent(ID));
        fixture.given(CREATED).when(new WithdrawEnrollmentCommand(ID)).expectEvents(new EnrollmentWithdrawnEvent(ID));
    }
}
