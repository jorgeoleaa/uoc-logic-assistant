package dev.jorgeolea.logic.syntax;

/**
 * An atom: one uppercase letter from A to Z.
 *
 * @param name the letter
 */
public record Atom(char name) implements Formula {

  public Atom {
    if (name < 'A' || name > 'Z') {
      throw new IllegalArgumentException("an atom is an uppercase letter A-Z: " + name);
    }
  }

  @Override
  public String toString() {
    return String.valueOf(name);
  }
}
