package tn.esprit.studentmanagement.departmentservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.studentmanagement.departmentservice.dto.DepartmentRequest;
import tn.esprit.studentmanagement.departmentservice.entities.Department;
import tn.esprit.studentmanagement.departmentservice.services.IDepartmentService;

import java.util.List;

@RestController
@RequestMapping("/departments")
@RequiredArgsConstructor
@Tag(name = "Departments", description = "Gestion des départements")
public class DepartmentController {

    private final IDepartmentService departmentService;

    @GetMapping
    @Operation(summary = "Lister tous les départements")
    public List<Department> getAll() {
        return departmentService.getAllDepartments();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un département (404 s'il n'existe pas)")
    public Department getById(@PathVariable Long id) {
        return departmentService.getDepartmentById(id);
    }

    @PostMapping
    @Operation(summary = "Créer un département")
    public ResponseEntity<Department> create(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(departmentService.createDepartment(request.toEntity()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un département")
    public Department update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return departmentService.updateDepartment(id, request.toEntity());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un département")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        departmentService.deleteDepartment(id);
        return ResponseEntity.noContent().build(); // 204
    }
}
