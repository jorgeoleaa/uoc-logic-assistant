package dev.jorgeolea.logic.bank;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** Checks an entry against the per-type schema of {@code bank/README.md}. */
public final class BankValidator {

  private static final Pattern ID = Pattern.compile("(uoc|pub)-[a-z0-9]+(-[a-z0-9]+)*");
  private static final Pattern ATOM = Pattern.compile("[A-Z]");
  private static final Set<String> TRUTH_VALUES = Set.of("V", "F");
  private static final Set<String> CLASSIFICATIONS = Set.of("tautology", "antinomy", "contingent");
  private static final Set<String> FORMS = Set.of("CNF", "DNF");
  private static final Set<String> MODES = Set.of("basic", "full");
  private static final Set<String> STRATEGIES = Set.of("general", "linear", "support-set");
  private static final Set<String> ERROR_CODES =
      Set.of(
          "RULE_NOT_APPLICABLE",
          "NOT_FREE",
          "INACCESSIBLE_REFERENCE",
          "WRONG_REFERENCES",
          "BAD_SUBPROOF_CLOSE",
          "RULE_NOT_ALLOWED",
          "CONCLUSION_NOT_REACHED");

  private BankValidator() {}

  /** Returns the problems of {@code entry}; empty when it follows the schema. */
  public static List<String> validate(BankEntry entry) {
    List<String> problems = new ArrayList<>();
    if (!ID.matcher(entry.id()).matches()) {
      problems.add("id '" + entry.id() + "' must match " + ID.pattern());
    }
    String fileName = entry.file().getFileName().toString();
    if (!fileName.equals(entry.id() + ".yaml")) {
      problems.add("id '" + entry.id() + "' does not match the file name '" + fileName + "'");
    }
    if (entry.source().isBlank()) {
      problems.add("source must not be blank");
    }

    if (entry.logic() == Logic.PREDICATE) {
      // Provisional: predicate logic is not specified in docs/PLAN.md yet.
      if (entry.expected().isEmpty()) {
        problems.add("expected must not be empty");
      }
      return problems;
    }
    if (entry.type().predicateOnly()) {
      problems.add("type '" + entry.type().yamlName() + "' is only allowed for predicate logic");
      return problems;
    }

    Map<String, Object> expected = entry.expected();
    switch (entry.type()) {
      case PARSE -> {
        requireInput(entry, problems);
        Optional<Boolean> wellFormed = bool(expected, "wellFormed", true, problems);
        for (String key : List.of("canonical", "parenthesized")) {
          if (expected.containsKey(key)) {
            string(expected, key, problems);
            if (wellFormed.isPresent() && !wellFormed.get()) {
              problems.add("expected." + key + " is only allowed when wellFormed is true");
            }
          }
        }
      }
      case TRUTH_TABLE -> {
        requireInput(entry, problems);
        List<String> atoms = atoms(expected, "atoms", true, problems);
        truthValues(expected, "values", 1 << atoms.size(), true, problems);
        if (expected.containsKey("classification")
            && !CLASSIFICATIONS.contains(String.valueOf(expected.get("classification")))) {
          problems.add("expected.classification must be one of " + CLASSIFICATIONS);
        }
      }
      case VALIDITY -> {
        requireInput(entry, problems);
        Optional<Boolean> valid = bool(expected, "valid", true, problems);
        Optional<Boolean> inconsistent = bool(expected, "inconsistentPremises", false, problems);
        List<?> counterexamples = counterexamples(expected, problems);
        if (valid.orElse(false) && !counterexamples.isEmpty()) {
          problems.add("a valid argument cannot have counterexamples");
        }
        if (inconsistent.orElse(false) && !valid.orElse(true)) {
          problems.add("inconsistent premises make the argument valid");
        }
      }
      case EQUIVALENCE -> {
        if (entry.left().isEmpty()) {
          problems.add("equivalence needs 'left'");
        }
        if (entry.right().isEmpty()) {
          problems.add("equivalence needs 'right'");
        }
        bool(expected, "equivalent", true, problems);
        if (expected.containsKey("atoms")) {
          int rows = 1 << atoms(expected, "atoms", true, problems).size();
          truthValues(expected, "leftValues", rows, false, problems);
          truthValues(expected, "rightValues", rows, false, problems);
        }
      }
      case NORMAL_FORM -> {
        requireInput(entry, problems);
        if (entry.form().filter(FORMS::contains).isEmpty()) {
          problems.add("normal-form needs 'form': CNF or DNF");
        }
        string(expected, "result", problems);
      }
      case RESOLUTION -> {
        if (entry.input().isEmpty() && entry.clauses().isEmpty()) {
          problems.add("resolution needs 'input' or 'clauses'");
        }
        if (!entry.clauses().containsAll(entry.supportSet())) {
          problems.add("every clause of 'supportSet' must be in 'clauses'");
        }
        entry
            .strategy()
            .filter(s -> !STRATEGIES.contains(s))
            .ifPresent(s -> problems.add("unknown strategy '" + s + "'"));
        bool(expected, "valid", true, problems);
        bool(expected, "inconsistentPremises", false, problems);
      }
      case NATURAL_DEDUCTION -> {
        requireInput(entry, problems);
        if (entry.mode().filter(MODES::contains).isEmpty()) {
          problems.add("natural-deduction needs 'mode': basic or full");
        }
        if (entry.solution().filter(s -> !s.isBlank()).isEmpty()) {
          problems.add("natural-deduction needs a 'solution' (the proof to check)");
        }
        bool(expected, "valid", true, problems);
        errors(expected, problems);
      }
      default -> throw new IllegalStateException("unhandled type " + entry.type());
    }
    return problems;
  }

  /** Ids that appear more than once, sorted. */
  public static List<String> duplicateIds(List<BankEntry> entries) {
    Set<String> seen = new HashSet<>();
    Set<String> duplicates = new TreeSet<>();
    for (BankEntry e : entries) {
      if (!seen.add(e.id())) {
        duplicates.add(e.id());
      }
    }
    return List.copyOf(duplicates);
  }

  private static void requireInput(BankEntry entry, List<String> problems) {
    if (entry.input().filter(s -> !s.isBlank()).isEmpty()) {
      problems.add("'input' is required for type " + entry.type().yamlName());
    }
  }

  private static Optional<Boolean> bool(
      Map<String, Object> expected, String key, boolean required, List<String> problems) {
    Object value = expected.get(key);
    if (value instanceof Boolean b) {
      return Optional.of(b);
    }
    if (value != null || required) {
      problems.add("expected." + key + " must be a boolean");
    }
    return Optional.empty();
  }

  private static void string(Map<String, Object> expected, String key, List<String> problems) {
    if (!(expected.get(key) instanceof String s) || s.isBlank()) {
      problems.add("expected." + key + " must be a non-blank string");
    }
  }

  private static List<String> atoms(
      Map<String, Object> expected, String key, boolean required, List<String> problems) {
    Object value = expected.get(key);
    if (!(value instanceof List<?> list)) {
      if (required) {
        problems.add("expected." + key + " must be a list of atoms");
      }
      return List.of();
    }
    List<String> atoms = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (Object item : list) {
      String atom = String.valueOf(item);
      if (!ATOM.matcher(atom).matches()) {
        problems.add("atom '" + atom + "' is not a single uppercase letter");
      }
      if (!seen.add(atom)) {
        problems.add("atom '" + atom + "' is repeated");
      }
      atoms.add(atom);
    }
    return atoms;
  }

  private static void truthValues(
      Map<String, Object> expected,
      String key,
      int rows,
      boolean required,
      List<String> problems) {
    Object value = expected.get(key);
    if (!(value instanceof List<?> list)) {
      if (value != null || required) {
        problems.add("expected." + key + " must be a list of V/F");
      }
      return;
    }
    if (!list.stream().allMatch(v -> TRUTH_VALUES.contains(String.valueOf(v)))) {
      problems.add("expected." + key + " must only contain V/F");
    }
    if (list.size() != rows) {
      problems.add(
          "expected." + key + " must have 2^n = " + rows + " entries (found " + list.size() + ")");
    }
  }

  private static List<?> counterexamples(Map<String, Object> expected, List<String> problems) {
    Object value = expected.get("counterexamples");
    if (value == null) {
      return List.of();
    }
    if (!(value instanceof List<?> list)) {
      problems.add("expected.counterexamples must be a list");
      return List.of();
    }
    for (Object item : list) {
      boolean ok =
          item instanceof Map<?, ?> m
              && m.entrySet().stream()
                  .allMatch(
                      e ->
                          ATOM.matcher(String.valueOf(e.getKey())).matches()
                              && TRUTH_VALUES.contains(String.valueOf(e.getValue())));
      if (!ok) {
        problems.add("expected.counterexamples items must map atoms to V/F: " + item);
      }
    }
    return list;
  }

  private static void errors(Map<String, Object> expected, List<String> problems) {
    Object value = expected.get("errors");
    if (value == null) {
      return;
    }
    if (!(value instanceof List<?> list)) {
      problems.add("expected.errors must be a list");
      return;
    }
    for (Object item : list) {
      if (!(item instanceof Map<?, ?> error)) {
        problems.add("expected.errors items must be mappings");
        continue;
      }
      if (error.get("line") == null) {
        problems.add("expected.errors item without 'line': " + error);
      }
      String code = String.valueOf(error.get("code"));
      if (!ERROR_CODES.contains(code)) {
        problems.add("unknown error code '" + code + "'");
      }
    }
  }
}
