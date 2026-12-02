package tn.esprit.studentmanagement.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// En test : pas d'enregistrement Eureka ni de clonage GitHub (le test ne dépend pas du réseau)
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.config.server.git.clone-on-start=false"
})
class ConfigServerApplicationTests {

    @Test
    void contextLoads() {
    }
}
