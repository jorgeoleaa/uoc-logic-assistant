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
class HintApiTest {

  @Autowired MockMvc mvc;

  @Test
  void naturalDeductionHintByLevel() throws Exception {
    mvc.perform(
            postJson(
                "/api/hints",
                """
                {"type": "natural-deduction", "input": "Q ∴ P → Q", "state": "1 Q P",
                 "mode": "basic", "level": 1}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.level").value(1))
        .andExpect(jsonPath("$.text", containsString("hipótesis")))
        .andExpect(jsonPath("$.line").doesNotExist());
    mvc.perform(
            postJson(
                "/api/hints",
                """
                {"type": "natural-deduction", "input": "Q ∴ P → Q", "state": "1 Q P",
                 "mode": "basic", "level": 3}\
                """))
        .andExpect(jsonPath("$.line").value("2  | P  H"));
  }

  @Test
  void resolutionHint() throws Exception {
    mvc.perform(
            postJson(
                "/api/hints",
                """
                {"type": "resolution", "input": "P → Q, P ∴ Q", "state": "",
                 "strategy": "general", "level": 3}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.line").value("1  ¬P ∨ Q  S"));
  }

  @Test
  void normalFormHint() throws Exception {
    mvc.perform(
            postJson(
                "/api/hints",
                """
                {"type": "normal-form", "input": "P → Q ∧ R", "form": "CNF", "level": 2}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.text", containsString("Implicación")));
  }

  @Test
  void levelOutOfRangeIs400() throws Exception {
    mvc.perform(
            postJson(
                "/api/hints",
                """
                {"type": "normal-form", "input": "P", "form": "CNF", "level": 4}\
                """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
  }

  @Test
  void errorsCarryAnExplanation() throws Exception {
    mvc.perform(
            postJson(
                "/api/natural-deduction/check",
                """
                {"input": "K → L, L ∴ K", "mode": "basic", "proof": "1 K → L P\\n2 L P\\n3 K E→ 1, 2"}\
                """))
        .andExpect(jsonPath("$.lines[2].errors[0].explanation", not(emptyString())));
  }
}
