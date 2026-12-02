package tn.esprit.studentmanagement.departmentservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tn.esprit.studentmanagement.departmentservice.entities.Department;
import tn.esprit.studentmanagement.departmentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.departmentservice.services.IDepartmentService;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DepartmentServiceApplicationTests {

    @Autowired
    private IDepartmentService departmentService;

    @Test
    void contextLoads() {
    }

    @Test
    void createThenGetDepartment() {
        Department created = departmentService.createDepartment(
                new Department(null, "Informatique", "Bloc A", "71000000", "Dr. Ben Ali"));

        assertNotNull(created.getIdDepartment());
        assertEquals("Informatique", departmentService.getDepartmentById(created.getIdDepartment()).getName());
    }

    @Test
    void getUnknownDepartmentThrowsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> departmentService.getDepartmentById(999L));
    }
}
