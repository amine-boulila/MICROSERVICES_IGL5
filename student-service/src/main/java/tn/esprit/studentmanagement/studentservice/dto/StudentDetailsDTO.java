package tn.esprit.studentmanagement.studentservice.dto;

import tn.esprit.studentmanagement.studentservice.entities.Student;

import java.time.LocalDate;

/**
 * Composition d'API : l'étudiant (student_db) + son département (récupéré via Feign).
 * C'est la « jointure » reconstruite au niveau applicatif, puisqu'elle est impossible en SQL
 * entre deux bases appartenant à deux services différents.
 */
public record StudentDetailsDTO(
        Long idStudent,
        String firstName,
        String lastName,
        String email,
        String phone,
        LocalDate dateOfBirth,
        String address,
        DepartmentDTO department
) {
    public static StudentDetailsDTO of(Student s, DepartmentDTO department) {
        return new StudentDetailsDTO(s.getIdStudent(), s.getFirstName(), s.getLastName(), s.getEmail(),
                s.getPhone(), s.getDateOfBirth(), s.getAddress(), department);
    }
}
