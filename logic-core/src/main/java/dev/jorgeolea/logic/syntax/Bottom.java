package dev.jorgeolea.logic.syntax;

/** □, the contradiction (infimum); also the empty clause. */
public record Bottom() implements Formula {

  @Override
  public String toString() {
    return "□";
  }
}
