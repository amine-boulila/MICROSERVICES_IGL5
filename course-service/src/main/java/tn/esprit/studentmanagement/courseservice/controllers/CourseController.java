package tn.esprit.studentmanagement.courseservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.studentmanagement.courseservice.entities.Course;
import tn.esprit.studentmanagement.courseservice.services.ICourseService;

import java.util.List;

@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
@Tag(name = "Courses", description = "Catalogue des cours")
public class CourseController {

    private final ICourseService courseService;

    @GetMapping
    @Operation(summary = "Lister tous les cours")
    public List<Course> getAll() {
        return courseService.getAllCourses();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Récupérer un cours par id (404 s'il n'existe pas)")
    public Course getById(@PathVariable Long id) {
        return courseService.getCourseById(id);
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Récupérer un cours par son code (ex. CS101)")
    public Course getByCode(@PathVariable String code) {
        return courseService.getCourseByCode(code);
    }

    @PostMapping
    @Operation(summary = "Créer un cours (409 si le code existe déjà)")
    public ResponseEntity<Course> create(@Valid @RequestBody Course course) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(course));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un cours")
    public Course update(@PathVariable Long id, @Valid @RequestBody Course course) {
        return courseService.updateCourse(id, course);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un cours")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        courseService.deleteCourse(id);
        return ResponseEntity.noContent().build();
    }
}
