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
class TruthTableApiTest {

  @Autowired MockMvc mvc;

  @Test
  void formulaTableInUocOrder() throws Exception {
    mvc.perform(
            postJson(
                "/api/truth-table",
                """
                {"input": "P → Q"}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.atoms", contains("P", "Q")))
        .andExpect(jsonPath("$.columns", hasItem("P → Q")))
        .andExpect(jsonPath("$.rows", hasSize(4)))
        .andExpect(jsonPath("$.rows[0].atoms", contains("V", "V")))
        .andExpect(jsonPath("$.rows[1].values[-1]").value("F"))
        .andExpect(jsonPath("$.classification").value("contingent"))
        .andExpect(jsonPath("$.steps").isNotEmpty());
  }

  @Test
  void argumentWithCounterexamples() throws Exception {
    mvc.perform(
            postJson(
                "/api/truth-table",
                """
                {"input": "P → Q, Q ∴ P"}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.valid").value(false))
        .andExpect(jsonPath("$.counterexamples", contains("P=F, Q=V")))
        .andExpect(jsonPath("$.inconsistentPremises").value(false));
  }

  @Test
  void inconsistentPremises() throws Exception {
    mvc.perform(
            postJson(
                "/api/truth-table",
                """
                {"input": "P, ¬P ∴ Q"}\
                """))
        .andExpect(jsonPath("$.valid").value(true))
        .andExpect(jsonPath("$.inconsistentPremises").value(true));
  }

  @Test
  void tooManyAtomsIs422() throws Exception {
    mvc.perform(
            postJson(
                "/api/truth-table",
                """
                {"input": "A ∧ B ∧ C ∧ D ∧ E ∧ F ∧ G ∧ H ∧ I ∧ J ∧ K"}\
                """))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("TOO_MANY_ATOMS"));
  }

  @Test
  void equivalence() throws Exception {
    mvc.perform(
            postJson(
                "/api/equivalence",
                """
                {"left": "P → Q", "right": "¬P ∨ Q"}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.equivalent").value(true))
        .andExpect(jsonPath("$.distinguishing").doesNotExist());
    mvc.perform(
            postJson(
                "/api/equivalence",
                """
                {"left": "P → Q", "right": "Q → P"}\
                """))
        .andExpect(jsonPath("$.equivalent").value(false))
        .andExpect(jsonPath("$.distinguishing").value("P=V, Q=F"));
  }
}
