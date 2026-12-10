package dev.jorgeolea.logic.trace;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ErrorCodeTest {

  /** The minimum list of natural-deduction errors in "Especificación del dominio". */
  @Test
  void containsTheMinimumNaturalDeductionCodes() {
    assertThat(Arrays.stream(ErrorCode.values()).map(Enum::name))
        .contains(
            "RULE_NOT_APPLICABLE",
            "NOT_FREE",
            "INACCESSIBLE_REFERENCE",
            "WRONG_REFERENCES",
            "BAD_SUBPROOF_CLOSE",
            "RULE_NOT_ALLOWED",
            "CONCLUSION_NOT_REACHED");
  }

  @ParameterizedTest
  @EnumSource(ErrorCode.class)
  void everyCodeHasASpanishDefaultMessage(ErrorCode code) {
    assertThat(code.defaultMessage()).isNotBlank().doesNotEndWith(".");
  }

  @Test
  void defaultMessagesAreDistinct() {
    assertThat(Arrays.stream(ErrorCode.values()).map(ErrorCode::defaultMessage))
        .doesNotHaveDuplicates();
  }
}
