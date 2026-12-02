package tn.esprit.studentmanagement.studentservice.services;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tn.esprit.studentmanagement.studentservice.clients.DepartmentClient;
import tn.esprit.studentmanagement.studentservice.dto.DepartmentDTO;
import tn.esprit.studentmanagement.studentservice.dto.StudentDetailsDTO;
import tn.esprit.studentmanagement.studentservice.entities.Student;
import tn.esprit.studentmanagement.studentservice.exceptions.DuplicateResourceException;
import tn.esprit.studentmanagement.studentservice.exceptions.InvalidReferenceException;
import tn.esprit.studentmanagement.studentservice.exceptions.RemoteServiceUnavailableException;
import tn.esprit.studentmanagement.studentservice.exceptions.ResourceNotFoundException;
import tn.esprit.studentmanagement.studentservice.repositories.StudentRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudentServiceImpl implements IStudentService {

    private final StudentRepository studentRepository;
    private final DepartmentClient departmentClient; // proxy Feign injecté comme un bean ordinaire

    @Override
    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    @Override
    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Étudiant introuvable : id=" + id));
    }

    @Override
    public List<Student> getStudentsByDepartment(Long departmentId) {
        // Requête purement locale : les étudiants et leur departmentId sont dans student_db
        return studentRepository.findByDepartmentId(departmentId);
    }

    @Override
    public StudentDetailsDTO getStudentDetails(Long id) {
        Student student = getStudentById(id);
        DepartmentDTO department = fetchDepartment(student.getDepartmentId()); // appel distant
        return StudentDetailsDTO.of(student, department);
    }

    @Override
    public Student createStudent(Student student) {
        if (studentRepository.existsByEmail(student.getEmail())) {
            throw new DuplicateResourceException("Un étudiant avec l'email " + student.getEmail() + " existe déjà");
        }
        // Pas de clé étrangère entre deux bases : la cohérence est vérifiée PAR LE CODE, via Feign
        fetchDepartment(student.getDepartmentId());
        student.setIdStudent(null);
        return studentRepository.save(student);
    }

    @Override
    public Student updateStudent(Long id, Student student) {
        Student existing = getStudentById(id);
        if (studentRepository.existsByEmailAndIdStudentNot(student.getEmail(), id)) {
            throw new DuplicateResourceException("Un étudiant avec l'email " + student.getEmail() + " existe déjà");
        }
        // On ne rappelle department-service que si le département change
        if (!student.getDepartmentId().equals(existing.getDepartmentId())) {
            fetchDepartment(student.getDepartmentId());
        }
        existing.setFirstName(student.getFirstName());
        existing.setLastName(student.getLastName());
        existing.setEmail(student.getEmail());
        existing.setPhone(student.getPhone());
        existing.setDateOfBirth(student.getDateOfBirth());
        existing.setAddress(student.getAddress());
        existing.setDepartmentId(student.getDepartmentId());
        return studentRepository.save(existing);
    }

    @Override
    public void deleteStudent(Long id) {
        studentRepository.delete(getStudentById(id));
    }

    /**
     * Appel distant vers department-service, avec TRADUCTION des erreurs Feign :
     *  - 404 distant              → InvalidReferenceException (400) : le departmentId fourni est faux
     *  - toute autre erreur Feign → RemoteServiceUnavailableException (503) :
     *    service arrêté, absent d'Eureka, connexion refusée, erreur 5xx...
     */
    private DepartmentDTO fetchDepartment(Long departmentId) {
        try {
            return departmentClient.getDepartmentById(departmentId);
        } catch (FeignException.NotFound e) {
            throw new InvalidReferenceException("Le département " + departmentId + " n'existe pas");
        } catch (FeignException e) {
            log.error("Appel à department-service échoué (status={}) : {}", e.status(), e.getMessage());
            throw new RemoteServiceUnavailableException(
                    "department-service est indisponible, réessayez plus tard", e);
        }
    }
}
