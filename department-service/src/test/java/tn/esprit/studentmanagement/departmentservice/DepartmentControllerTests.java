package tn.esprit.studentmanagement.departmentservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tests de l'API REST (CRUD complet + erreurs 400/404), sur base H2. */
@SpringBootTest
@AutoConfigureMockMvc
class DepartmentControllerTests {

    @Autowired
    private MockMvc mvc;

    @Test
    void crudCycle() throws Exception {
        String body = mvc.perform(post("/departments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Génie logiciel\",\"location\":\"Bloc B\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idDepartment").isNumber())
                .andReturn().getResponse().getContentAsString();
        long id = com.jayway.jsonpath.JsonPath.<Number>read(body, "$.idDepartment").longValue();

        mvc.perform(get("/departments")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Génie logiciel")));
        mvc.perform(put("/departments/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"GL\",\"head\":\"Dr. X\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("GL"));
        mvc.perform(delete("/departments/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/departments/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void blankNameIsRejected() throws Exception {
        mvc.perform(post("/departments").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
