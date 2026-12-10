package dev.jorgeolea.logic.syntax;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Ten erroneous inputs: each error carries the column, what was found and what was expected. */
class SyntaxErrorTest {

  static Stream<Arguments> errors() {
    return Stream.of(
        Arguments.of(
            "P ∧",
            ErrorCode.UNEXPECTED_TOKEN,
            4,
            "columna 4: se esperaba un átomo o '(' y se encontró el final de la entrada"),
        Arguments.of(
            "∧ P",
            ErrorCode.UNEXPECTED_TOKEN,
            1,
            "columna 1: se esperaba un átomo o '(' y se encontró '∧'"),
        Arguments.of(
            "(P ∧ Q",
            ErrorCode.UNEXPECTED_TOKEN,
            7,
            "columna 7: se esperaba una conectiva o ')' y se encontró el final de la entrada"),
        Arguments.of(
            "P ∧ Q)",
            ErrorCode.UNEXPECTED_TOKEN,
            6,
            "columna 6: se esperaba una conectiva o el final de la entrada y se encontró ')'"),
        Arguments.of(
            "PQ",
            ErrorCode.UNEXPECTED_TOKEN,
            2,
            "columna 2: se esperaba una conectiva o el final de la entrada y se encontró 'Q'"),
        Arguments.of(
            "P ↔ Q",
            ErrorCode.UNSUPPORTED_CONNECTIVE,
            3,
            "columna 3: el módulo no usa '↔'; escribe (A → B) ∧ (B → A)"),
        Arguments.of(
            "p ∧ q",
            ErrorCode.UNKNOWN_SYMBOL,
            1,
            "columna 1: el símbolo 'p' no forma parte del lenguaje; los átomos se escriben en mayúscula"),
        Arguments.of(
            "P v Q",
            ErrorCode.UNKNOWN_SYMBOL,
            3,
            "columna 3: el símbolo 'v' no forma parte del lenguaje; para la disyunción usa '∨' o '|'"),
        Arguments.of(
            "P ∧ ∧ Q",
            ErrorCode.UNEXPECTED_TOKEN,
            5,
            "columna 5: se esperaba un átomo o '(' y se encontró '∧'"),
        Arguments.of(
            "",
            ErrorCode.UNEXPECTED_TOKEN,
            1,
            "columna 1: se esperaba un átomo o '(' y se encontró el final de la entrada"),
        Arguments.of(
            "[P ∧ Q]",
            ErrorCode.UNSUPPORTED_BRACKET,
            1,
            "columna 1: usa paréntesis '(' y ')' en lugar de '['"),
        Arguments.of(
            "P - Q",
            ErrorCode.UNKNOWN_SYMBOL,
            3,
            "columna 3: el símbolo '-' no forma parte del lenguaje"),
        Arguments.of(
            "P ⊕ Q",
            ErrorCode.UNSUPPORTED_CONNECTIVE,
            3,
            "columna 3: el módulo no usa '⊕'; escribe (A ∨ B) ∧ ¬(A ∧ B)"));
  }

  @ParameterizedTest(name = "\"{0}\"")
  @MethodSource("errors")
  void reportsColumnFoundAndExpected(String input, ErrorCode code, int column, String message) {
    Result<Formula> result = Parser.parseFormula(input);

    assertThat(result.isOk()).isFalse();
    EngineError error = result.errors().getFirst();
    assertThat(error.code()).isEqualTo(code);
    assertThat(error.message()).isEqualTo(message);
    assertThat(error.span()).isPresent();
    assertThat(error.span().orElseThrow().start()).isEqualTo(column);
  }

  @ParameterizedTest
  @MethodSource("argumentErrors")
  void argumentErrors(String input, int column, String message) {
    Result<Argument> result = Parser.parseArgument(input);

    assertThat(result.isOk()).isFalse();
    assertThat(result.errors().getFirst().message()).isEqualTo(message);
    assertThat(result.errors().getFirst().span().orElseThrow().start()).isEqualTo(column);
  }

  static Stream<Arguments> argumentErrors() {
    return Stream.of(
        Arguments.of(
            "P → Q",
            6,
            "columna 6: se esperaba una conectiva, ',' o '∴' y se encontró el final de la entrada"),
        Arguments.of("P, ∴ Q", 4, "columna 4: se esperaba un átomo o '(' y se encontró '∴'"),
        Arguments.of(
            "P ∴", 4, "columna 4: se esperaba un átomo o '(' y se encontró el final de la entrada"),
        Arguments.of(
            "P ∴ Q ∴ R",
            7,
            "columna 7: se esperaba una conectiva o el final de la entrada y se encontró '∴'"));
  }
}
