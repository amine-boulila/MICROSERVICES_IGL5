package tn.esprit.studentmanagement.studentservice.services;

import tn.esprit.studentmanagement.studentservice.dto.StudentDetailsDTO;
import tn.esprit.studentmanagement.studentservice.entities.Student;

import java.util.List;

public interface IStudentService {
    List<Student> getAllStudents();

    Student getStudentById(Long id);

    List<Student> getStudentsByDepartment(Long departmentId);

    StudentDetailsDTO getStudentDetails(Long id);

    Student createStudent(Student student);

    Student updateStudent(Long id, Student student);

    void deleteStudent(Long id);
}
