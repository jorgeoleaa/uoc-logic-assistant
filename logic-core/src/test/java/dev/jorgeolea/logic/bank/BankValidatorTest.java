package dev.jorgeolea.logic.bank;

import static dev.jorgeolea.logic.bank.EntryBuilder.entry;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BankValidatorTest {

  private static List<String> problems(EntryBuilder builder) {
    return BankValidator.validate(builder.build());
  }

  @Test
  void aValidParseEntryHasNoProblems() {
    Map<String, Object> expected =
        Map.of("wellFormed", true, "canonical", "P", "parenthesized", "P");

    assertThat(problems(entry("pub-1", ExerciseType.PARSE).expected(expected))).isEmpty();
  }

  @Test
  void idMustMatchTheFileName() {
    EntryBuilder renamed =
        entry("pub-1", ExerciseType.PARSE).expected(Map.of("wellFormed", true)).file("other.yaml");

    assertThat(problems(renamed)).anyMatch(p -> p.contains("file name"));
  }

  @Test
  void idMustStartWithUocOrPub() {
    assertThat(problems(entry("x-1", ExerciseType.PARSE).expected(Map.of("wellFormed", true))))
        .anyMatch(p -> p.contains("id"));
  }

  @Test
  void parseNeedsWellFormed() {
    assertThat(problems(entry("pub-1", ExerciseType.PARSE)))
        .anyMatch(p -> p.contains("wellFormed"));
  }

  @Test
  void malformedFormulasCannotHaveACanonicalForm() {
    Map<String, Object> expected = Map.of("wellFormed", false, "canonical", "P");

    assertThat(problems(entry("pub-1", ExerciseType.PARSE).expected(expected)))
        .anyMatch(p -> p.contains("canonical"));
  }

  @Test
  void truthTableNeedsTwoToTheNValues() {
    Map<String, Object> expected =
        Map.of("atoms", List.of("P", "Q"), "values", List.of("V", "F", "V"));

    assertThat(problems(entry("pub-1", ExerciseType.TRUTH_TABLE).expected(expected)))
        .anyMatch(p -> p.contains("2^n = 4"));
  }

  @Test
  void truthTableValuesAreVOrF() {
    Map<String, Object> expected = Map.of("atoms", List.of("P"), "values", List.of("1", "0"));

    assertThat(problems(entry("pub-1", ExerciseType.TRUTH_TABLE).expected(expected)))
        .anyMatch(p -> p.contains("V/F"));
  }

  @Test
  void truthTableAtomsAreSingleUppercaseLettersWithoutRepetition() {
    Map<String, Object> expected =
        Map.of("atoms", List.of("p", "P", "P"), "values", List.of("V", "V", "V", "V"));

    assertThat(problems(entry("pub-1", ExerciseType.TRUTH_TABLE).expected(expected)))
        .anyMatch(p -> p.contains("'p' is not a single uppercase letter"))
        .anyMatch(p -> p.contains("'P' is repeated"));
  }

  @Test
  void classificationMustBeKnown() {
    Map<String, Object> expected =
        Map.of("atoms", List.of("P"), "values", List.of("V", "V"), "classification", "tautologia");

    assertThat(problems(entry("pub-1", ExerciseType.TRUTH_TABLE).expected(expected)))
        .anyMatch(p -> p.contains("classification"));
  }

  @Test
  void validityNeedsValid() {
    assertThat(problems(entry("pub-1", ExerciseType.VALIDITY)))
        .anyMatch(p -> p.contains("expected.valid"));
  }

  @Test
  void counterexamplesMapAtomsToTruthValues() {
    Map<String, Object> expected =
        Map.of("valid", false, "counterexamples", List.of(Map.of("P", "true")));

    assertThat(problems(entry("pub-1", ExerciseType.VALIDITY).expected(expected)))
        .anyMatch(p -> p.contains("counterexamples"));
  }

  @Test
  void aValidArgumentCannotHaveCounterexamples() {
    Map<String, Object> expected =
        Map.of("valid", true, "counterexamples", List.of(Map.of("P", "V")));

    assertThat(problems(entry("pub-1", ExerciseType.VALIDITY).expected(expected)))
        .anyMatch(p -> p.contains("counterexamples"));
  }

  @Test
  void inconsistentPremisesMakeTheArgumentValid() {
    Map<String, Object> expected = Map.of("valid", false, "inconsistentPremises", true);

    assertThat(problems(entry("pub-1", ExerciseType.VALIDITY).expected(expected)))
        .anyMatch(p -> p.contains("inconsistent"));
  }

  @Test
  void equivalenceNeedsLeftAndRight() {
    Map<String, Object> expected = Map.of("equivalent", true);

    assertThat(problems(entry("pub-1", ExerciseType.EQUIVALENCE).expected(expected)))
        .anyMatch(p -> p.contains("'left'"))
        .anyMatch(p -> p.contains("'right'"));
  }

  @Test
  void normalFormNeedsFormAndResult() {
    assertThat(problems(entry("pub-1", ExerciseType.NORMAL_FORM)))
        .anyMatch(p -> p.contains("'form'"))
        .anyMatch(p -> p.contains("expected.result"));
  }

  @Test
  void naturalDeductionNeedsModeSolutionAndValid() {
    assertThat(problems(entry("pub-1", ExerciseType.NATURAL_DEDUCTION)))
        .anyMatch(p -> p.contains("'mode'"))
        .anyMatch(p -> p.contains("'solution'"))
        .anyMatch(p -> p.contains("expected.valid"));
  }

  @Test
  void naturalDeductionErrorsUseKnownCodes() {
    Map<String, Object> error = Map.of("line", 4, "code", "WRONG_RULE", "reason", "x");
    EntryBuilder withErrors =
        entry("pub-1", ExerciseType.NATURAL_DEDUCTION)
            .mode("basic")
            .solution("1  P  P")
            .expected(Map.of("valid", false, "errors", List.of(error)));

    assertThat(problems(withErrors)).containsExactly("unknown error code 'WRONG_RULE'");
  }

  @Test
  void resolutionNeedsAnInputOrClauses() {
    EntryBuilder noInput =
        entry("pub-1", ExerciseType.RESOLUTION).noInput().expected(Map.of("valid", true));

    assertThat(problems(noInput)).anyMatch(p -> p.contains("'clauses'"));
  }

  @Test
  void predicateOnlyTypesAreRejectedInPropositionalEntries() {
    EntryBuilder skolem =
        entry("pub-1", ExerciseType.SKOLEM_NORMAL_FORM).expected(Map.of("result", "x"));

    assertThat(problems(skolem)).anyMatch(p -> p.contains("predicate logic"));
  }

  @Test
  void predicateEntriesOnlyNeedANonEmptyExpected() {
    EntryBuilder predicate =
        entry("uoc-pred-1", ExerciseType.SKOLEM_NORMAL_FORM)
            .logic(Logic.PREDICATE)
            .expected(Map.of("result", "x"));

    assertThat(problems(predicate)).isEmpty();
    assertThat(problems(predicate.expected(Map.of()))).isNotEmpty();
  }

  @Test
  void duplicateIdsAreReported() {
    BankEntry a = entry("pub-1", ExerciseType.PARSE).build();
    BankEntry b = entry("pub-1", ExerciseType.PARSE).build();
    BankEntry c = entry("pub-2", ExerciseType.PARSE).build();

    assertThat(BankValidator.duplicateIds(List.of(a, b, c))).containsExactly("pub-1");
  }
}
