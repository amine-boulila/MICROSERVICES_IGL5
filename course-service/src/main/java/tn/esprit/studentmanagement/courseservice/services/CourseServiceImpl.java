package tn.esprit.studentmanagement.courseservice.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.studentmanagement.courseservice.entities.Course;
import tn.esprit.studentmanagement.courseservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.courseservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.courseservice.repositories.CourseRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements ICourseService {

    private final CourseRepository courseRepository;

    @Override
    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    @Override
    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cours introuvable : id=" + id));
    }

    @Override
    public Course getCourseByCode(String code) {
        return courseRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Cours introuvable : code=" + code));
    }

    @Override
    public Course createCourse(Course course) {
        // Règle métier : le code d'un cours est unique (409 Conflict sinon)
        if (courseRepository.existsByCode(course.getCode())) {
            throw new DuplicateResourceException("Un cours avec le code " + course.getCode() + " existe déjà");
        }
        course.setIdCourse(null);
        return courseRepository.save(course);
    }

    @Override
    public Course updateCourse(Long id, Course course) {
        Course existing = getCourseById(id);
        if (courseRepository.existsByCodeAndIdCourseNot(course.getCode(), id)) {
            throw new DuplicateResourceException("Un cours avec le code " + course.getCode() + " existe déjà");
        }
        existing.setName(course.getName());
        existing.setCode(course.getCode());
        existing.setCredit(course.getCredit());
        existing.setDescription(course.getDescription());
        return courseRepository.save(existing);
    }

    @Override
    public void deleteCourse(Long id) {
        courseRepository.delete(getCourseById(id));
    }
}
