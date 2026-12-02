package tn.esprit.studentmanagement.enrollmentservice.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

/**
 * BONUS — changer l'algorithme d'équilibrage pour UN service précis.
 *
 * Par défaut, Spring Cloud LoadBalancer utilise le ROUND-ROBIN (chacun son tour).
 * Si app.loadbalancer.course-service.random=true, les appels vers course-service
 * utilisent RandomLoadBalancer (instance tirée au hasard).
 *
 * Activation : --app.loadbalancer.course-service.random=true au démarrage.
 */
@Configuration
@ConditionalOnProperty(name = "app.loadbalancer.course-service.random", havingValue = "true")
@LoadBalancerClient(name = "course-service", configuration = RandomLoadBalancerConfig.class)
public class CourseServiceLoadBalancerConfig {
}
