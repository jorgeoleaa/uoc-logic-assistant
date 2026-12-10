package dev.jorgeolea.logic.semantics;

import dev.jorgeolea.logic.syntax.Atom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A truth value for each atom, in column order.
 *
 * @param atoms the atoms, in column order
 * @param values the value of each atom
 */
public record Interpretation(List<Atom> atoms, List<Boolean> values) {

  public Interpretation {
    atoms = List.copyOf(atoms);
    values = List.copyOf(values);
    if (atoms.size() != values.size()) {
      throw new IllegalArgumentException("one value per atom");
    }
  }

  /** The value of an atom of this interpretation. */
  public boolean value(Atom atom) {
    int index = atoms.indexOf(atom);
    if (index < 0) {
      throw new IllegalArgumentException("atom not interpreted: " + atom);
    }
    return values.get(index);
  }

  /** Atom name to {@code "V"}/{@code "F"}, in column order. */
  public Map<String, String> toVf() {
    Map<String, String> map = new LinkedHashMap<>();
    for (int i = 0; i < atoms.size(); i++) {
      map.put(String.valueOf(atoms.get(i).name()), values.get(i) ? "V" : "F");
    }
    return map;
  }

  @Override
  public String toString() {
    return IntStream.range(0, atoms.size())
        .mapToObj(i -> atoms.get(i).name() + "=" + (values.get(i) ? "V" : "F"))
        .collect(Collectors.joining(", "));
  }
}
