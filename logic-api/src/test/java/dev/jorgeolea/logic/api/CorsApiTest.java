package dev.jorgeolea.logic.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The production site and its Cloudflare Pages previews (one subdomain per deploy). */
@SpringBootTest(
    properties =
        "logic.cors.allowed-origins=https://uoc-logic.pages.dev,https://*.uoc-logic.pages.dev")
@AutoConfigureMockMvc
class CorsApiTest {

  @Autowired MockMvc mvc;

  private ResultActions preflight(String origin) throws Exception {
    return mvc.perform(
        options("/api/formulas/parse")
            .header("Origin", origin)
            .header("Access-Control-Request-Method", "POST"));
  }

  @Test
  void theConfiguredOriginIsAllowed() throws Exception {
    preflight("https://uoc-logic.pages.dev")
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "https://uoc-logic.pages.dev"));
  }

  @Test
  void aPreviewSubdomainMatchesThePattern() throws Exception {
    preflight("https://3f2a1b.uoc-logic.pages.dev")
        .andExpect(status().isOk())
        .andExpect(
            header().string("Access-Control-Allow-Origin", "https://3f2a1b.uoc-logic.pages.dev"));
  }

  @Test
  void anyOtherOriginIsRejected() throws Exception {
    preflight("https://evil.example.com").andExpect(status().isForbidden());
  }
}
