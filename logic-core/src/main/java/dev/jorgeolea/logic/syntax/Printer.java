package dev.jorgeolea.logic.syntax;

import java.util.stream.Collectors;

/**
 * The two printings of the module. Pure functions: they cannot fail and have no trace.
 *
 * <ul>
 *   <li>Canonical: no outer parentheses and none the UOC priorities make unnecessary.
 *   <li>Parenthesized: every compound operand in parentheses, showing the full reading order.
 * </ul>
 */
public final class Printer {

  private Printer() {}

  public static String canonical(Formula f) {
    return print(f, true);
  }

  public static String parenthesized(Formula f) {
    return print(f, false);
  }

  public static String canonical(Argument a) {
    String premises =
        a.premises().stream().map(Printer::canonical).collect(Collectors.joining(", "));
    return (premises.isEmpty() ? "" : premises + " ") + "∴ " + canonical(a.conclusion());
  }

  private static String print(Formula f, boolean canonical) {
    return switch (f) {
      case Atom a -> String.valueOf(a.name());
      case Top t -> "■";
      case Bottom b -> "□";
      case Not n -> "¬" + operand(n, n.operand(), false, canonical);
      case Binary b ->
          operand(b, b.left(), true, canonical)
              + " "
              + b.symbol()
              + " "
              + operand(b, b.right(), false, canonical);
    };
  }

  private static String operand(Formula parent, Formula child, boolean left, boolean canonical) {
    String text = print(child, canonical);
    boolean wrap = canonical ? needsParentheses(parent, child, left) : isCompound(child);
    return wrap ? "(" + text + ")" : text;
  }

  private static boolean isCompound(Formula f) {
    return f instanceof Not || f instanceof Binary;
  }

  /**
   * Whether {@code child}, as the left or right operand of {@code parent}, needs parentheses to be
   * read the same under the UOC priorities.
   */
  static boolean needsParentheses(Formula parent, Formula child, boolean left) {
    if (!(child instanceof Binary)) {
      return false;
    }
    return switch (parent) {
      case Not n -> true;
      case Implies i -> child instanceof Implies && !left;
      case And a -> child instanceof Implies || !left;
      case Or o -> child instanceof Implies || !left;
      default -> false;
    };
  }
}
