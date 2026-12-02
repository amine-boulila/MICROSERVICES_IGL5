package tn.esprit.studentmanagement.courseservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tn.esprit.studentmanagement.courseservice.entities.Course;
import tn.esprit.studentmanagement.courseservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.courseservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.courseservice.services.ICourseService;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CourseServiceApplicationTests {

    @Autowired
    private ICourseService courseService;

    @Test
    void contextLoads() {
    }

    @Test
    void createThenFindByCode() {
        Course created = courseService.createCourse(new Course(null, "Algorithmique", "CS101", 4, "Bases"));

        assertNotNull(created.getIdCourse());
        assertEquals("Algorithmique", courseService.getCourseByCode("CS101").getName());
    }

    @Test
    void duplicateCodeIsRejected() {
        courseService.createCourse(new Course(null, "Réseaux", "NET200", 3, null));

        assertThrows(DuplicateResourceException.class,
                () -> courseService.createCourse(new Course(null, "Réseaux bis", "NET200", 3, null)));
    }

    @Test
    void getUnknownCourseThrowsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> courseService.getCourseById(999L));
    }
}
