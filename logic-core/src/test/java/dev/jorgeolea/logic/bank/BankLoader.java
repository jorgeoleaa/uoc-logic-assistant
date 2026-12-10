package dev.jorgeolea.logic.bank;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import tools.jackson.core.JacksonException;
import tools.jackson.dataformat.yaml.YAMLMapper;

/** Reads every {@code *.yaml} file under a folder (recursively) as a {@link BankEntry}. */
public final class BankLoader {

  private static final YAMLMapper YAML = YAMLMapper.builder().build();

  private static final Set<String> KNOWN_KEYS =
      Set.of(
          "id",
          "logic",
          "source",
          "type",
          "input",
          "left",
          "right",
          "mode",
          "form",
          "strategy",
          "clauses",
          "supportSet",
          "expected",
          "solution",
          "review",
          "notes");

  private BankLoader() {}

  /**
   * Loads the entries under {@code folder}, sorted by path. A missing folder is an empty bank.
   *
   * @throws BankFormatException if a file is not valid YAML or misses a required field
   */
  public static List<BankEntry> load(Path folder) {
    if (!Files.isDirectory(folder)) {
      return List.of();
    }
    try (Stream<Path> files = Files.walk(folder)) {
      return files
          .filter(Files::isRegularFile)
          .filter(p -> p.getFileName().toString().endsWith(".yaml"))
          .sorted()
          .map(BankLoader::read)
          .toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static BankEntry read(Path file) {
    Object tree;
    try {
      tree = YAML.readValue(Files.readString(file), Object.class);
    } catch (JacksonException e) {
      throw new BankFormatException(file, "invalid YAML: " + e.getMessage(), e);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    if (!(tree instanceof Map<?, ?> raw)) {
      throw new BankFormatException(file, "the document must be a YAML mapping");
    }
    for (Object key : raw.keySet()) {
      if (!KNOWN_KEYS.contains(String.valueOf(key))) {
        throw new BankFormatException(file, "unknown field '" + key + "'");
      }
    }

    String logicName = required(file, raw, "logic");
    String typeName = required(file, raw, "type");
    return new BankEntry(
        required(file, raw, "id"),
        Logic.fromYaml(logicName)
            .orElseThrow(() -> new BankFormatException(file, "unknown logic '" + logicName + "'")),
        required(file, raw, "source"),
        ExerciseType.fromYaml(typeName)
            .orElseThrow(() -> new BankFormatException(file, "unknown type '" + typeName + "'")),
        optional(file, raw, "input"),
        optional(file, raw, "left"),
        optional(file, raw, "right"),
        optional(file, raw, "mode"),
        optional(file, raw, "form"),
        optional(file, raw, "strategy"),
        stringList(file, raw, "clauses"),
        stringList(file, raw, "supportSet"),
        expected(file, raw),
        optional(file, raw, "solution"),
        optional(file, raw, "review"),
        file);
  }

  private static String required(Path file, Map<?, ?> raw, String key) {
    return optional(file, raw, key)
        .orElseThrow(() -> new BankFormatException(file, "missing required field '" + key + "'"));
  }

  private static Optional<String> optional(Path file, Map<?, ?> raw, String key) {
    Object value = raw.get(key);
    if (value == null) {
      return Optional.empty();
    }
    if (!(value instanceof String s)) {
      throw new BankFormatException(file, "field '" + key + "' must be a string");
    }
    return Optional.of(s);
  }

  private static List<String> stringList(Path file, Map<?, ?> raw, String key) {
    Object value = raw.get(key);
    if (value == null) {
      return List.of();
    }
    if (!(value instanceof List<?> list) || !list.stream().allMatch(String.class::isInstance)) {
      throw new BankFormatException(file, "field '" + key + "' must be a list of strings");
    }
    return list.stream().map(String.class::cast).toList();
  }

  private static Map<String, Object> expected(Path file, Map<?, ?> raw) {
    Object value = raw.get("expected");
    if (!(value instanceof Map<?, ?> map)) {
      throw new BankFormatException(file, "field 'expected' must be a mapping");
    }
    Map<String, Object> copy = new LinkedHashMap<>();
    map.forEach((k, v) -> copy.put(String.valueOf(k), v));
    return Collections.unmodifiableMap(copy);
  }
}
