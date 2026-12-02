package tn.esprit.studentmanagement.enrollmentservice.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.studentmanagement.enrollmentservice.dto.CourseDTO;

/** Client Feign vers course-service (nom Eureka, résolu par LoadBalancer). */
@FeignClient(name = "course-service")
public interface CourseClient {

    @GetMapping("/courses/{id}")
    CourseDTO getCourseById(@PathVariable("id") Long id);
}
