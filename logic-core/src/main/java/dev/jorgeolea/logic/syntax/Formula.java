package dev.jorgeolea.logic.syntax;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedSet;

/** A formula of the propositional language. Immutable; equal formulas are equal trees. */
public sealed interface Formula permits Atom, Not, Binary, Top, Bottom {

  /** The atoms in order of first appearance, reading left to right. */
  default List<Atom> atoms() {
    SequencedSet<Atom> atoms = new LinkedHashSet<>();
    collectAtoms(this, atoms);
    return List.copyOf(atoms);
  }

  /** Number of connectives. */
  default int connectives() {
    return switch (this) {
      case Atom a -> 0;
      case Top t -> 0;
      case Bottom b -> 0;
      case Not n -> 1 + n.operand().connectives();
      case Binary b -> 1 + b.left().connectives() + b.right().connectives();
    };
  }

  private static void collectAtoms(Formula f, SequencedSet<Atom> into) {
    switch (f) {
      case Atom a -> into.add(a);
      case Top t -> {}
      case Bottom b -> {}
      case Not n -> collectAtoms(n.operand(), into);
      case Binary b -> {
        collectAtoms(b.left(), into);
        collectAtoms(b.right(), into);
      }
    }
  }
}
