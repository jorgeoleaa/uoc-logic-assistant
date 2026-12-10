package dev.jorgeolea.logic.trace;

import static org.assertj.core.api.Assertions.assertThat;

import dev.jorgeolea.logic.bank.BankEntry;
import dev.jorgeolea.logic.bank.BankLoader;
import dev.jorgeolea.logic.bank.BankPaths;
import dev.jorgeolea.logic.bank.Logic;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Acceptance: every error code that a propositional bank entry expects is an {@link ErrorCode}.
 * Reads {@code bank/public} and, when present locally, {@code bank/uoc}.
 */
class BankErrorCodesTest {

  private static final Set<String> CODES =
      Arrays.stream(ErrorCode.values()).map(Enum::name).collect(Collectors.toSet());

  @TestFactory
  Stream<DynamicTest> expectedErrorCodesExist() {
    List<BankEntry> withCodes =
        Stream.concat(
                BankLoader.load(BankPaths.publicBank()).stream(),
                BankLoader.load(BankPaths.uocBank()).stream())
            .filter(e -> e.logic() == Logic.PROPOSITIONAL)
            .filter(e -> !codes(e).isEmpty())
            .toList();
    assertThat(withCodes).as("bank entries with error codes").isNotEmpty();
    return withCodes.stream()
        .map(e ->
            DynamicTest.dynamicTest(
                e.id() + " (" + e.source() + ")", () -> assertThat(CODES).containsAll(codes(e))));
  }

  private static List<String> codes(BankEntry entry) {
    if (!(entry.expected().get("errors") instanceof List<?> errors)) {
      return List.of();
    }
    return errors.stream()
        .filter(Map.class::isInstance)
        .map(m -> String.valueOf(((Map<?, ?>) m).get("code")))
        .toList();
  }
}
