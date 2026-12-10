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
class ResolutionApiTest {

  @Autowired MockMvc mvc;

  @Test
  void generalResolution() throws Exception {
    mvc.perform(
            postJson(
                "/api/resolution",
                """
                {"input": "P → Q, P ∴ Q", "strategy": "general", "simplify": false}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.valid").value(true))
        .andExpect(jsonPath("$.clauses", contains("¬P ∨ Q", "P", "¬Q")))
        .andExpect(jsonPath("$.derivation[-1].clause").value("□"))
        .andExpect(jsonPath("$.derivation[0].origin").value("S"))
        .andExpect(jsonPath("$.text").isString());
  }

  @Test
  void supportSetWithInconsistentPremises() throws Exception {
    mvc.perform(
            postJson(
                "/api/resolution",
                """
                {"input": "P, ¬P ∴ Q", "strategy": "support-set"}\
                """))
        .andExpect(jsonPath("$.valid").value(true))
        .andExpect(jsonPath("$.inconsistentPremises").value(true))
        .andExpect(jsonPath("$.supportSet", contains("¬Q")));
  }

  @Test
  void checkAWrittenResolution() throws Exception {
    mvc.perform(
            postJson(
                "/api/resolution/check",
                """
                {"input": "P → Q, P ∴ Q", "linear": false,
                 "text": "1 ¬P ∨ Q S\\n2 P S\\n3 ¬Q S\\n4 Q R 1, 2\\n5 □ R 3, 4"}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.valid").value(true))
        .andExpect(jsonPath("$.lines", hasSize(5)));
  }

  @Test
  void checkReportsTheWrongLine() throws Exception {
    mvc.perform(
            postJson(
                "/api/resolution/check",
                """
                {"input": "P → Q, P ∴ Q", "linear": false,
                 "text": "1 ¬P ∨ Q S\\n2 P S\\n3 ¬Q S\\n4 P R 1, 2"}\
                """))
        .andExpect(jsonPath("$.valid").value(false))
        .andExpect(jsonPath("$.lines[3].correct").value(false))
        .andExpect(jsonPath("$.lines[3].errors[0].code").value("WRONG_RESOLVENT"))
        .andExpect(jsonPath("$.errors[0].code").value("EMPTY_CLAUSE_NOT_REACHED"));
  }

  @Test
  void malformedLineIs400() throws Exception {
    mvc.perform(
            postJson(
                "/api/resolution/check",
                """
                {"input": "P ∴ P", "text": "uno P S"}\
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("MALFORMED_LINE"));
  }
}
