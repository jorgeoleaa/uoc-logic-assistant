package dev.jorgeolea.logic.resolution;

import dev.jorgeolea.logic.normalform.Clause;
import dev.jorgeolea.logic.normalform.NormalForm;
import dev.jorgeolea.logic.syntax.Argument;
import dev.jorgeolea.logic.syntax.Parser;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class ResolutionTestSupport {

  private ResolutionTestSupport() {}

  static Argument argument(String text) {
    return Parser.parseArgument(text).toOptional().orElseThrow();
  }

  static Clause clause(String text) {
    if (text.equals("□")) {
      return Clause.EMPTY;
    }
    return NormalForm.readCnf(Parser.parseFormula(text).toOptional().orElseThrow())
        .clauses()
        .getFirst();
  }

  static List<Clause> clauses(String... texts) {
    return java.util.Arrays.stream(texts).map(ResolutionTestSupport::clause).toList();
  }

  static Set<Set<Object>> asSets(List<Clause> clauses) {
    Set<Set<Object>> sets = new HashSet<>();
    for (Clause c : clauses) {
      sets.add(new HashSet<>(c.literals()));
    }
    return sets;
  }
}
