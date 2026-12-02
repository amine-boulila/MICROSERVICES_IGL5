package tn.esprit.studentmanagement.departmentservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.studentmanagement.departmentservice.entities.Department;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
}
