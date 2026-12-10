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
class NaturalDeductionApiTest {

  @Autowired MockMvc mvc;

  @Test
  void validProof() throws Exception {
    mvc.perform(
            postJson(
                "/api/natural-deduction/check",
                """
                {"input": "P → Q, ¬Q ∴ ¬P", "mode": "basic",
                 "proof": "1 P → Q P\\n2 ¬Q P\\n3 | P H\\n4 | Q E→ 3, 1\\n5 | ¬Q it 2\\n6 ¬P I¬ 3, 4, 5"}\
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.valid").value(true))
        .andExpect(jsonPath("$.lines", hasSize(6)))
        .andExpect(jsonPath("$.lines[3].level").value(1))
        .andExpect(jsonPath("$.lines[5].rule").value("I¬ 3, 4, 5"));
  }

  @Test
  void derivedRuleInBasicMode() throws Exception {
    mvc.perform(
            postJson(
                "/api/natural-deduction/check",
                """
                {"input": "P → Q, ¬Q ∴ ¬P", "mode": "basic",
                 "proof": "1 P → Q P\\n2 ¬Q P\\n3 ¬P MT 1, 2"}\
                """))
        .andExpect(jsonPath("$.valid").value(false))
        .andExpect(jsonPath("$.lines[2].errors[0].code").value("RULE_NOT_ALLOWED"))
        .andExpect(jsonPath("$.lines[2].errors[0].message", not(emptyString())));
  }

  @Test
  void conclusionNotReached() throws Exception {
    mvc.perform(
            postJson(
                "/api/natural-deduction/check",
                """
                {"input": "P ∴ Q", "mode": "full", "proof": "1 P P"}\
                """))
        .andExpect(jsonPath("$.valid").value(false))
        .andExpect(jsonPath("$.errors[0].code").value("CONCLUSION_NOT_REACHED"));
  }
}
