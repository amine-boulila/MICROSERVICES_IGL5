package tn.esprit.studentmanagement.enrollmentservice;

import org.junit.jupiter.api.Test;
import tn.esprit.studentmanagement.enrollmentservice.entities.Enrollment;
import tn.esprit.studentmanagement.enrollmentservice.entities.Status;
import tn.esprit.studentmanagement.enrollmentservice.exceptions.InvalidStatusTransitionException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de la MACHINE À ÉTATS, sans Spring ni base : le modèle riche se teste en Java pur.
 */
class EnrollmentTest {

    @Test
    void newEnrollmentIsActiveDatedTodayWithoutGrade() {
        Enrollment e = Enrollment.create(1L, 2L);
        assertEquals(Status.ACTIVE, e.getStatus());
        assertEquals(LocalDate.now(), e.getEnrollmentDate());
        assertNull(e.getGrade());
    }

    @Test
    void passingGradeCompletesTheEnrollment() {
        Enrollment e = Enrollment.create(1L, 2L);
        e.assignGrade(14.5);
        assertEquals(Status.COMPLETED, e.getStatus());
        assertEquals(14.5, e.getGrade());
    }

    @Test
    void gradeExactlyTenCompletes() {
        Enrollment e = Enrollment.create(1L, 2L);
        e.assignGrade(10);
        assertEquals(Status.COMPLETED, e.getStatus());
    }

    @Test
    void failingGradeFailsTheEnrollment() {
        Enrollment e = Enrollment.create(1L, 2L);
        e.assignGrade(8);
        assertEquals(Status.FAILED, e.getStatus());
    }

    @Test
    void gradeOutOfRangeIsRejected() {
        Enrollment e = Enrollment.create(1L, 2L);
        assertThrows(IllegalArgumentException.class, () -> e.assignGrade(21));
        assertThrows(IllegalArgumentException.class, () -> e.assignGrade(-1));
        assertEquals(Status.ACTIVE, e.getStatus()); // état inchangé
    }

    @Test
    void cannotGradeAWithdrawnEnrollment() {
        Enrollment e = Enrollment.create(1L, 2L);
        e.withdraw();
        assertThrows(InvalidStatusTransitionException.class, () -> e.assignGrade(15));
        assertEquals(Status.WITHDRAWN, e.getStatus());
    }

    @Test
    void cannotDropACompletedEnrollment() {
        Enrollment e = Enrollment.create(1L, 2L);
        e.assignGrade(12);
        assertThrows(InvalidStatusTransitionException.class, e::drop);
    }

    @Test
    void cannotGradeTwice() {
        Enrollment e = Enrollment.create(1L, 2L);
        e.assignGrade(12);
        assertThrows(InvalidStatusTransitionException.class, () -> e.assignGrade(16));
        assertEquals(12, e.getGrade());
    }
}
