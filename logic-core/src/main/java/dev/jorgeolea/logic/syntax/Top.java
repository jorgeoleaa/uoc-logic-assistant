package dev.jorgeolea.logic.syntax;

/** ■, the theorem (supremum). */
public record Top() implements Formula {

  @Override
  public String toString() {
    return "■";
  }
}
