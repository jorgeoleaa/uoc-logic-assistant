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
class FormulaApiTest {

  @Autowired MockMvc mvc;

  @Test
  void parsesWithTheUocPrecedence() throws Exception {
    mvc.perform(
            postJson(
                "/api/formulas/parse",
                """
                {"input": "P & Q | R -> S"}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.kind").value("formula"))
        .andExpect(jsonPath("$.canonical").value("P ∧ Q ∨ R → S"))
        .andExpect(jsonPath("$.parenthesized").value("((P ∧ Q) ∨ R) → S"))
        .andExpect(jsonPath("$.atoms", contains("P", "Q", "R", "S")));
  }

  @Test
  void parsesAnArgument() throws Exception {
    mvc.perform(
            postJson(
                "/api/formulas/parse",
                """
                {"input": "P -> Q, P :. Q"}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.kind").value("argument"))
        .andExpect(jsonPath("$.canonical").value("P → Q, P ∴ Q"));
  }

  @Test
  void syntaxErrorIs400WithTheColumn() throws Exception {
    mvc.perform(
            postJson(
                "/api/formulas/parse",
                """
                {"input": "P ∧ ∧ Q"}\
                """))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
        .andExpect(jsonPath("$.code").value("UNEXPECTED_TOKEN"))
        .andExpect(jsonPath("$.column").value(5))
        .andExpect(jsonPath("$.detail", containsString("columna 5")));
  }

  @Test
  void syntaxErrorCarriesAnExplanationForTheStudent() throws Exception {
    mvc.perform(
            postJson(
                "/api/formulas/parse",
                """
                {"input": "P ∧ ∧ Q"}\
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.explanation", containsString("falta un átomo o un paréntesis")));
  }

  @Test
  void missingInputIs400() throws Exception {
    mvc.perform(postJson("/api/formulas/parse", "{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
  }

  @Test
  void tooLongInputIs422() throws Exception {
    String input = "P ∧ ".repeat(600) + "P";
    mvc.perform(postJson("/api/formulas/parse", "{\"input\": \"" + input + "\"}"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("INPUT_TOO_LONG"));
  }

  @Test
  void openApiDescribesTheEndpoints() throws Exception {
    mvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['/api/formulas/parse']").exists())
        .andExpect(jsonPath("$.paths['/api/natural-deduction/check']").exists());
  }

  @Test
  void corsAllowsTheConfiguredOrigin() throws Exception {
    mvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options(
                    "/api/formulas/parse")
                .header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "POST"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
  }
}
