package dev.jorgeolea.logic.trace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class EngineErrorTest {

  @Test
  void ofUsesTheDefaultMessageAndNoPosition() {
    EngineError error = EngineError.of(ErrorCode.NOT_FREE);

    assertThat(error.code()).isEqualTo(ErrorCode.NOT_FREE);
    assertThat(error.message()).isEqualTo(ErrorCode.NOT_FREE.defaultMessage());
    assertThat(error.span()).isEmpty();
  }

  @Test
  void ofWithASpecificReason() {
    EngineError error =
        EngineError.of(ErrorCode.RULE_NOT_APPLICABLE, "E→ al revés: de B y A → B no se obtiene A");

    assertThat(error.message()).isEqualTo("E→ al revés: de B y A → B no se obtiene A");
    assertThat(error.span()).isEmpty();
  }

  @Test
  void atKeepsThePosition() {
    EngineError error = EngineError.at(ErrorCode.WRONG_REFERENCES, "Falta una línea", Span.at(4));

    assertThat(error.span()).contains(Span.at(4));
  }

  @Test
  void rejectsNullsAndBlankMessages() {
    assertThatThrownBy(() -> EngineError.of(null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> new EngineError(ErrorCode.NOT_FREE, null, Optional.empty()))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> new EngineError(ErrorCode.NOT_FREE, "x", null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> EngineError.of(ErrorCode.NOT_FREE, " "))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
