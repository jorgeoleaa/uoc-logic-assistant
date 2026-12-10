package dev.jorgeolea.logic.api;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.deduction.Rule;
import dev.jorgeolea.logic.normalform.Law;
import dev.jorgeolea.logic.trace.ErrorCode;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.MessageSource;

/** Every error code, rule and law has its Spanish explanation. */
@SpringBootTest
class MessagesTest {

  @Autowired MessageSource messages;

  private String get(String key) {
    return messages.getMessage(key, null, null, Locale.forLanguageTag("es"));
  }

  @Test
  void everyErrorCode() {
    for (ErrorCode code : ErrorCode.values()) {
      assertThat(get("error." + code.name())).as(code.name()).isNotBlank();
    }
  }

  @Test
  void everyRule() {
    for (Rule rule : Rule.values()) {
      assertThat(get("rule." + rule.name())).as(rule.name()).isNotBlank();
    }
  }

  @Test
  void everyLaw() {
    for (Law law : Law.values()) {
      assertThat(get("law." + law.name())).as(law.name()).isNotBlank();
    }
  }
}
