package dev.jorgeolea.logic.bank;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Test helper: builds {@link BankEntry} values with sensible defaults. */
final class EntryBuilder {

  private final String id;
  private Logic logic = Logic.PROPOSITIONAL;
  private final ExerciseType type;
  private Optional<String> input = Optional.of("P");
  private Optional<String> mode = Optional.empty();
  private Optional<String> solution = Optional.empty();
  private final List<String> clauses = List.of();
  private Map<String, Object> expected = Map.of();
  private Path file;

  private EntryBuilder(String id, ExerciseType type) {
    this.id = id;
    this.type = type;
    this.file = Path.of(id + ".yaml");
  }

  static EntryBuilder entry(String id, ExerciseType type) {
    return new EntryBuilder(id, type);
  }

  EntryBuilder logic(Logic value) {
    this.logic = value;
    return this;
  }

  EntryBuilder noInput() {
    this.input = Optional.empty();
    return this;
  }

  EntryBuilder mode(String value) {
    this.mode = Optional.of(value);
    return this;
  }

  EntryBuilder solution(String value) {
    this.solution = Optional.of(value);
    return this;
  }

  EntryBuilder expected(Map<String, Object> value) {
    this.expected = value;
    return this;
  }

  EntryBuilder file(String name) {
    this.file = Path.of(name);
    return this;
  }

  BankEntry build() {
    return new BankEntry(
        id,
        logic,
        "original",
        type,
        input,
        Optional.empty(),
        Optional.empty(),
        mode,
        Optional.empty(),
        Optional.empty(),
        clauses,
        List.of(),
        expected,
        solution,
        Optional.empty(),
        file);
  }
}
