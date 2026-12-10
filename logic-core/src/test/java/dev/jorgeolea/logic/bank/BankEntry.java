package dev.jorgeolea.logic.bank;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One exercise of the bank. The format is documented in {@code bank/README.md}.
 *
 * @param expected the type-specific expected result, unmodifiable
 * @param file the YAML file the entry was read from
 */
public record BankEntry(
    String id,
    Logic logic,
    String source,
    ExerciseType type,
    Optional<String> input,
    Optional<String> left,
    Optional<String> right,
    Optional<String> mode,
    Optional<String> form,
    Optional<String> strategy,
    List<String> clauses,
    List<String> supportSet,
    Map<String, Object> expected,
    Optional<String> solution,
    Optional<String> review,
    Path file) {}
