package tn.esprit.studentmanagement.studentservice;

import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.esprit.studentmanagement.studentservice.clients.DepartmentClient;
import tn.esprit.studentmanagement.studentservice.dto.DepartmentDTO;
import tn.esprit.studentmanagement.studentservice.dto.StudentDetailsDTO;
import tn.esprit.studentmanagement.studentservice.entities.Student;
import tn.esprit.studentmanagement.studentservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.studentservice.exceptions.InvalidReferenceException;
import tn.esprit.studentmanagement.studentservice.exceptions.RemoteServiceUnavailableException;
import tn.esprit.studentmanagement.studentservice.repositories.StudentRepository;
import tn.esprit.studentmanagement.studentservice.services.IStudentService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest
class StudentServiceApplicationTests {

    @Autowired
    private IStudentService studentService;

    @Autowired
    private StudentRepository studentRepository;

    // Remplace le proxy Feign par un mock : on simule les réponses de department-service
    @MockitoBean
    private DepartmentClient departmentClient;

    private static final DepartmentDTO INFO = new DepartmentDTO(1L, "Informatique", "Bloc A", "71000001", "Dr. X");

    @BeforeEach
    void setUp() {
        studentRepository.deleteAll();
        when(departmentClient.getDepartmentById(1L)).thenReturn(INFO);
        when(departmentClient.getDepartmentById(999L)).thenThrow(feignError(404));
        when(departmentClient.getDepartmentById(500L)).thenThrow(feignError(503));
    }

    @Test
    void createStudentWithExistingDepartment() {
        Student created = studentService.createStudent(student("ali@test.tn", 1L));
        assertNotNull(created.getIdStudent());
    }

    @Test
    void createStudentWithUnknownDepartmentIsRejected() {
        assertThrows(InvalidReferenceException.class,
                () -> studentService.createStudent(student("ali@test.tn", 999L)));
        assertEquals(0, studentRepository.count()); // rien n'a été enregistré
    }

    @Test
    void createStudentWhenDepartmentServiceIsDownGives503() {
        assertThrows(RemoteServiceUnavailableException.class,
                () -> studentService.createStudent(student("ali@test.tn", 500L)));
    }

    @Test
    void duplicateEmailIsRejected() {
        studentService.createStudent(student("ali@test.tn", 1L));
        assertThrows(DuplicateResourceException.class,
                () -> studentService.createStudent(student("ali@test.tn", 1L)));
    }

    @Test
    void detailsContainTheDepartment() {
        Student created = studentService.createStudent(student("ali@test.tn", 1L));
        StudentDetailsDTO details = studentService.getStudentDetails(created.getIdStudent());
        assertEquals("Informatique", details.department().name());
    }

    private static Student student(String email, Long departmentId) {
        return new Student(null, "Ali", "Ben Salah", email, "20000000",
                LocalDate.of(2002, 5, 10), "Tunis", departmentId);
    }

    private static FeignException feignError(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "/departments/x", Map.of(), null,
                StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("getDepartmentById",
                feign.Response.builder().status(status).reason("test").request(request).headers(Map.of()).build());
    }
}
