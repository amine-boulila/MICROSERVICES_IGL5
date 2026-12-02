package tn.esprit.studentmanagement.courseservice.services;

import tn.esprit.studentmanagement.courseservice.entities.Course;

import java.util.List;

public interface ICourseService {
    List<Course> getAllCourses();

    Course getCourseById(Long id);

    Course getCourseByCode(String code);

    Course createCourse(Course course);

    Course updateCourse(Long id, Course course);

    void deleteCourse(Long id);
}
