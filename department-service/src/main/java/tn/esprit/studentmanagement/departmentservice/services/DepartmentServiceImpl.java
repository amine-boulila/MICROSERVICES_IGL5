package tn.esprit.studentmanagement.departmentservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.studentmanagement.departmentservice.entities.Department;
import tn.esprit.studentmanagement.departmentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.departmentservice.repositories.DepartmentRepository;

import java.util.List;

@Service
@RequiredArgsConstructor // injection par constructeur (champ final)
public class DepartmentServiceImpl implements IDepartmentService {

    private final DepartmentRepository departmentRepository;

    @Override
    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    @Override
    public Department getDepartmentById(Long id) {
        // 404 explicite plutôt qu'un null ou une 500 : les autres services
        // (student-service via Feign) pourront distinguer "inexistant" de "en panne".
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Département introuvable : id=" + id));
    }

    @Override
    public Department createDepartment(Department department) {
        department.setIdDepartment(null); // l'id est généré par la base
        return departmentRepository.save(department);
    }

    @Override
    public Department updateDepartment(Long id, Department department) {
        Department existing = getDepartmentById(id);
        existing.setName(department.getName());
        existing.setLocation(department.getLocation());
        existing.setPhone(department.getPhone());
        existing.setHead(department.getHead());
        return departmentRepository.save(existing);
    }

    @Override
    public void deleteDepartment(Long id) {
        Department existing = getDepartmentById(id);
        departmentRepository.delete(existing);
    }
}
