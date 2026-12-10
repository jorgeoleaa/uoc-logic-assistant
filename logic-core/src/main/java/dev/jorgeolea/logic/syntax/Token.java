package dev.jorgeolea.logic.syntax;

import dev.jorgeolea.logic.trace.Span;
import java.util.Objects;

/**
 * A token with the text the user typed and its columns.
 *
 * @param kind the kind
 * @param text the text as typed (e.g. {@code "->"}); empty for the end of input
 * @param span the columns
 */
public record Token(TokenKind kind, String text, Span span) {

  public Token {
    Objects.requireNonNull(kind, "kind");
    Objects.requireNonNull(text, "text");
    Objects.requireNonNull(span, "span");
  }

  /** How the token is named in an error message. */
  String describe() {
    return kind == TokenKind.END ? "el final de la entrada" : "'" + text + "'";
  }
}
