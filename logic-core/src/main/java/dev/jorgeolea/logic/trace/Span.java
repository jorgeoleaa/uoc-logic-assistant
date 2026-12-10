package dev.jorgeolea.logic.trace;

/**
 * A range of columns in the text the user typed, as shown in error messages.
 *
 * @param start first column, counted from 1
 * @param end last column, inclusive; equal to {@code start} for a single column
 */
public record Span(int start, int end) {

  public Span {
    if (start < 1) {
      throw new IllegalArgumentException("columns start at 1: " + start);
    }
    if (end < start) {
      throw new IllegalArgumentException("end " + end + " is before start " + start);
    }
  }

  /** A single column. */
  public static Span at(int column) {
    return new Span(column, column);
  }

  /** Number of columns covered. */
  public int length() {
    return end - start + 1;
  }
}
