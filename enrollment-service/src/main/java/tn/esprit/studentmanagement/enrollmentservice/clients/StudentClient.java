package tn.esprit.studentmanagement.enrollmentservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.studentmanagement.enrollmentservice.dto.StudentDTO;

/** Client Feign vers student-service (nom Eureka, résolu par LoadBalancer). */
@FeignClient(name = "student-service")
public interface StudentClient {

    @GetMapping("/students/{id}")
    StudentDTO getStudentById(@PathVariable("id") Long id);
}
