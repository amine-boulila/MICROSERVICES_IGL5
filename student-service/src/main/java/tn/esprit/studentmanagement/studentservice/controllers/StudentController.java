package tn.esprit.studentmanagement.studentservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.studentmanagement.studentservice.dto.StudentDetailsDTO;
import tn.esprit.studentmanagement.studentservice.entities.Student;
import tn.esprit.studentmanagement.studentservice.services.IStudentService;

import java.util.List;

@RestController
@RequestMapping("/students")
@RequiredArgsConstructor
@Tag(name = "Students", description = "Gestion des étudiants")
public class StudentController {

    private final IStudentService studentService;

    @GetMapping
    @Operation(summary = "Lister tous les étudiants")
    public List<Student> getAll() {
        return studentService.getAllStudents();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un étudiant (404 s'il n'existe pas)")
    public Student getById(@PathVariable Long id) {
        return studentService.getStudentById(id);
    }

    @GetMapping("/{id}/details")
    @Operation(summary = "Étudiant + son département (appel Feign vers department-service)")
    public StudentDetailsDTO getDetails(@PathVariable Long id) {
        return studentService.getStudentDetails(id);
    }

    @GetMapping("/department/{departmentId}")
    @Operation(summary = "Étudiants d'un département (remplace Department.students du monolithe)")
    public List<Student> getByDepartment(@PathVariable Long departmentId) {
        return studentService.getStudentsByDepartment(departmentId);
    }

    @PostMapping
    @Operation(summary = "Créer un étudiant (le departmentId est vérifié via Feign)")
    public ResponseEntity<Student> create(@Valid @RequestBody Student student) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.createStudent(student));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un étudiant")
    public Student update(@PathVariable Long id, @Valid @RequestBody Student student) {
        return studentService.updateStudent(id, student);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un étudiant")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }
}
