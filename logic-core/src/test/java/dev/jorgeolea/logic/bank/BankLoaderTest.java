package dev.jorgeolea.logic.bank;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BankLoaderTest {

  @TempDir Path dir;

  private Path write(String relative, String yaml) throws IOException {
    Path file = dir.resolve(relative);
    Files.createDirectories(file.getParent());
    Files.writeString(file, yaml);
    return file;
  }

  @Test
  void loadsEveryFieldOfANaturalDeductionEntry() throws IOException {
    write(
        "uoc-09k.yaml",
        """
        id: uoc-09k
        logic: propositional
        source: "PID_00265957, ejercicio 9k, p. 84; solución p. 93"
        type: natural-deduction
        mode: basic
        input: "P → Q, P → ¬Q ∴ ¬P"
        expected:
          valid: true
        solution: |
          1  P → Q   P
          2  P → ¬Q  P
          3  | P     H
          4  | Q     E→ 1, 3
          5  | ¬Q    E→ 2, 3
          6  ¬P      I¬ 3, 4, 5
        review: "check line 5"
        """);

    List<BankEntry> entries = BankLoader.load(dir);

    assertThat(entries).hasSize(1);
    BankEntry entry = entries.getFirst();
    assertThat(entry.id()).isEqualTo("uoc-09k");
    assertThat(entry.logic()).isEqualTo(Logic.PROPOSITIONAL);
    assertThat(entry.type()).isEqualTo(ExerciseType.NATURAL_DEDUCTION);
    assertThat(entry.source()).contains("ejercicio 9k");
    assertThat(entry.mode()).contains("basic");
    assertThat(entry.input()).contains("P → Q, P → ¬Q ∴ ¬P");
    assertThat(entry.expected()).containsEntry("valid", true);
    assertThat(entry.solution()).hasValueSatisfying(s -> assertThat(s).contains("I¬ 3, 4, 5"));
    assertThat(entry.review()).contains("check line 5");
    assertThat(entry.file().getFileName().toString()).isEqualTo("uoc-09k.yaml");
  }

  @Test
  void optionalFieldsAreEmptyWhenAbsent() throws IOException {
    write(
        "pub-parse-01.yaml",
        """
        id: pub-parse-01
        logic: propositional
        source: original
        type: parse
        input: "P ∧ Q ∨ R"
        expected:
          wellFormed: true
        """);

    BankEntry entry = BankLoader.load(dir).getFirst();

    assertThat(entry.mode()).isEmpty();
    assertThat(entry.solution()).isEmpty();
    assertThat(entry.review()).isEmpty();
    assertThat(entry.left()).isEmpty();
    assertThat(entry.right()).isEmpty();
    assertThat(entry.form()).isEmpty();
    assertThat(entry.strategy()).isEmpty();
    assertThat(entry.clauses()).isEmpty();
    assertThat(entry.supportSet()).isEmpty();
  }

  @Test
  void loadsEquivalenceAndClauseFields() throws IOException {
    write(
        "a/pub-eq-01.yaml",
        """
        id: pub-eq-01
        logic: propositional
        source: original
        type: equivalence
        left: "P → Q"
        right: "¬P ∨ Q"
        expected:
          equivalent: true
        """);
    write(
        "b/pub-res-01.yaml",
        """
        id: pub-res-01
        logic: propositional
        source: original
        type: resolution
        strategy: support-set
        clauses: ["¬A ∨ B", "A", "¬B"]
        supportSet: ["¬B"]
        expected:
          valid: true
        """);

    List<BankEntry> entries = BankLoader.load(dir);

    assertThat(entries).extracting(BankEntry::id).containsExactly("pub-eq-01", "pub-res-01");
    assertThat(entries.get(0).left()).contains("P → Q");
    assertThat(entries.get(0).right()).contains("¬P ∨ Q");
    assertThat(entries.get(1).strategy()).contains("support-set");
    assertThat(entries.get(1).clauses()).containsExactly("¬A ∨ B", "A", "¬B");
    assertThat(entries.get(1).supportSet()).containsExactly("¬B");
  }

  @Test
  void readsSubfoldersAndIgnoresNonYamlFiles() throws IOException {
    write("propositional/uoc-01a.yaml", minimal("uoc-01a"));
    write("predicate/uoc-pred-01a.yaml", minimal("uoc-pred-01a"));
    write("INDEX.md", "# index");

    assertThat(BankLoader.load(dir))
        .extracting(BankEntry::id)
        .containsExactlyInAnyOrder("uoc-01a", "uoc-pred-01a");
  }

  @Test
  void aMissingFolderIsAnEmptyBank() {
    assertThat(BankLoader.load(dir.resolve("does-not-exist"))).isEmpty();
  }

  @Test
  void malformedYamlNamesTheFile() throws IOException {
    write("broken.yaml", "id: [unclosed\n");

    assertThatThrownBy(() -> BankLoader.load(dir))
        .isInstanceOf(BankFormatException.class)
        .hasMessageContaining("broken.yaml");
  }

  @Test
  void aMissingRequiredFieldNamesTheFieldAndTheFile() throws IOException {
    write(
        "no-type.yaml",
        """
        id: no-type
        logic: propositional
        source: original
        input: "P"
        expected:
          wellFormed: true
        """);

    assertThatThrownBy(() -> BankLoader.load(dir))
        .isInstanceOf(BankFormatException.class)
        .hasMessageContaining("no-type.yaml")
        .hasMessageContaining("type");
  }

  @Test
  void anUnknownTypeNamesTheValue() throws IOException {
    write("odd.yaml", minimal("odd").replace("type: parse", "type: tableaux"));

    assertThatThrownBy(() -> BankLoader.load(dir))
        .isInstanceOf(BankFormatException.class)
        .hasMessageContaining("tableaux");
  }

  @Test
  void expectedMustBeAMap() throws IOException {
    write("flat.yaml", minimal("flat").replace("expected:\n  wellFormed: true", "expected: yes"));

    assertThatThrownBy(() -> BankLoader.load(dir))
        .isInstanceOf(BankFormatException.class)
        .hasMessageContaining("expected");
  }

  @Test
  void expectedMapIsUnmodifiable() throws IOException {
    write("x.yaml", minimal("x"));

    Map<String, Object> expected = BankLoader.load(dir).getFirst().expected();

    assertThatThrownBy(() -> expected.put("k", "v"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  static String minimal(String id) {
    return """
        id: %s
        logic: propositional
        source: original
        type: parse
        input: "P"
        expected:
          wellFormed: true
        """
        .formatted(id);
  }
}
