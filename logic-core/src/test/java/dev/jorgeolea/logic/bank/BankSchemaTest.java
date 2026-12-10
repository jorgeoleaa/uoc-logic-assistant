package dev.jorgeolea.logic.bank;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/**
 * Format check of the real bank: every entry of {@code bank/public} and, when it exists locally,
 * {@code bank/uoc} follows {@code bank/README.md}. Each failure names the entry and its source.
 */
class BankSchemaTest {

  private static final Set<ExerciseType> PROPOSITIONAL_TYPES =
      EnumSet.of(
          ExerciseType.PARSE,
          ExerciseType.TRUTH_TABLE,
          ExerciseType.VALIDITY,
          ExerciseType.EQUIVALENCE,
          ExerciseType.NORMAL_FORM,
          ExerciseType.RESOLUTION,
          ExerciseType.NATURAL_DEDUCTION);

  @TestFactory
  Stream<DynamicTest> publicEntriesFollowTheSchema() {
    return schemaTests(BankLoader.load(BankPaths.publicBank()));
  }

  @TestFactory
  Stream<DynamicTest> uocEntriesFollowTheSchema() {
    assumeTrue(Files.isDirectory(BankPaths.uocBank()), "bank/uoc is not present (never in CI)");
    return schemaTests(BankLoader.load(BankPaths.uocBank()));
  }

  @Test
  void publicBankCoversEveryPropositionalType() {
    List<BankEntry> entries = BankLoader.load(BankPaths.publicBank());

    assertThat(entries).hasSizeGreaterThanOrEqualTo(25);
    assertThat(entries).allMatch(e -> e.logic() == Logic.PROPOSITIONAL);
    assertThat(entries.stream().map(BankEntry::type).collect(Collectors.toSet()))
        .containsAll(PROPOSITIONAL_TYPES);
  }

  @Test
  void idsAreUniqueAcrossBothBanks() {
    List<BankEntry> all =
        Stream.concat(
                BankLoader.load(BankPaths.publicBank()).stream(),
                BankLoader.load(BankPaths.uocBank()).stream())
            .toList();

    assertThat(BankValidator.duplicateIds(all)).isEmpty();
  }

  @Test
  void publicEntriesAreOriginal() {
    assertThat(BankLoader.load(BankPaths.publicBank()))
        .allSatisfy(
            e -> {
              assertThat(e.id()).startsWith("pub-");
              assertThat(e.source()).isEqualTo("original");
            });
  }

  private static Stream<DynamicTest> schemaTests(List<BankEntry> entries) {
    return entries.stream()
        .map(
            e ->
                DynamicTest.dynamicTest(
                    e.id() + " (" + e.source() + ")",
                    () -> assertThat(BankValidator.validate(e)).as(e.file().toString()).isEmpty()));
  }
}
