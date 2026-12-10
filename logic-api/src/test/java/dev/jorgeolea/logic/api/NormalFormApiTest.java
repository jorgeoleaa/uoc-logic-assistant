package dev.jorgeolea.logic.api;

import static dev.jorgeolea.logic.api.ApiTestSupport.postJson;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class NormalFormApiTest {

  @Autowired MockMvc mvc;

  @Test
  void cnfWithLaws() throws Exception {
    mvc.perform(
            postJson(
                "/api/normal-form",
                """
                {"input": "P → Q ∧ R", "form": "CNF"}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.form").value("CNF"))
        .andExpect(jsonPath("$.clauses", contains("¬P ∨ Q", "¬P ∨ R")))
        .andExpect(jsonPath("$.steps[*].rule", hasItem(containsString("Distributividad"))));
  }

  @Test
  void unknownFormIs400() throws Exception {
    mvc.perform(
            postJson(
                "/api/normal-form",
                """
                {"input": "P", "form": "XNF"}\
                """))
        .andExpect(status().isBadRequest());
  }
}
