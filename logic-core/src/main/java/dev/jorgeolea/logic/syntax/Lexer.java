package dev.jorgeolea.logic.syntax;

import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import dev.jorgeolea.logic.trace.Span;
import java.util.ArrayList;
import java.util.List;

/**
 * Splits the input into tokens. Columns count characters (code points) from 1. Whitespace is
 * ignored. ASCII aliases: {@code ~ !} for ¬, {@code &} for ∧, {@code |} for ∨, {@code ->} for →,
 * {@code :.} for ∴.
 */
public final class Lexer {

  private Lexer() {}

  /** The tokens, always ending with {@link TokenKind#END}, or the first lexical error. */
  public static Result<List<Token>> tokenize(String input) {
    int[] cps = input.codePoints().toArray();
    List<Token> tokens = new ArrayList<>();
    int i = 0;
    while (i < cps.length) {
      int c = cps[i];
      int column = i + 1;
      if (Character.isWhitespace(c)) {
        i++;
        continue;
      }
      TokenKind kind = single(c);
      if (kind != null) {
        tokens.add(new Token(kind, Character.toString(c), Span.at(column)));
        i++;
        continue;
      }
      if (c == '-' && i + 1 < cps.length && cps[i + 1] == '>') {
        tokens.add(new Token(TokenKind.IMPLIES, "->", new Span(column, column + 1)));
        i += 2;
        continue;
      }
      if (c == ':' && i + 1 < cps.length && cps[i + 1] == '.') {
        tokens.add(new Token(TokenKind.THEREFORE, ":.", new Span(column, column + 1)));
        i += 2;
        continue;
      }
      if (c == '<' && i + 2 < cps.length && cps[i + 1] == '-' && cps[i + 2] == '>') {
        return Result.failed(
            EngineError.at(
                ErrorCode.UNSUPPORTED_CONNECTIVE,
                "columna " + column + ": el módulo no usa '<->'; escribe (A → B) ∧ (B → A)",
                new Span(column, column + 2)));
      }
      return Result.failed(unknown(c, column));
    }
    tokens.add(new Token(TokenKind.END, "", Span.at(cps.length + 1)));
    return Result.ok(tokens);
  }

  private static TokenKind single(int c) {
    if (c >= 'A' && c <= 'Z') {
      return TokenKind.ATOM;
    }
    return switch (c) {
      case '¬', '~', '!' -> TokenKind.NOT;
      case '∧', '&' -> TokenKind.AND;
      case '∨', '|' -> TokenKind.OR;
      case '→' -> TokenKind.IMPLIES;
      case '■' -> TokenKind.TOP;
      case '□' -> TokenKind.BOTTOM;
      case '(' -> TokenKind.LEFT_PAREN;
      case ')' -> TokenKind.RIGHT_PAREN;
      case ',' -> TokenKind.COMMA;
      case '∴' -> TokenKind.THEREFORE;
      default -> null;
    };
  }

  private static EngineError unknown(int c, int column) {
    String symbol = Character.toString(c);
    String prefix = "columna " + column + ": ";
    Span span = Span.at(column);
    return switch (c) {
      case '↔', '⇔' ->
          EngineError.at(
              ErrorCode.UNSUPPORTED_CONNECTIVE,
              prefix + "el módulo no usa '" + symbol + "'; escribe (A → B) ∧ (B → A)",
              span);
      case '⊕', '⊻' ->
          EngineError.at(
              ErrorCode.UNSUPPORTED_CONNECTIVE,
              prefix + "el módulo no usa '" + symbol + "'; escribe (A ∨ B) ∧ ¬(A ∧ B)",
              span);
      case '[', ']', '{', '}' ->
          EngineError.at(
              ErrorCode.UNSUPPORTED_BRACKET,
              prefix + "usa paréntesis '(' y ')' en lugar de '" + symbol + "'",
              span);
      case 'v' ->
          EngineError.at(
              ErrorCode.UNKNOWN_SYMBOL,
              prefix
                  + "el símbolo 'v' no forma parte del lenguaje; para la disyunción usa '∨' o '|'",
              span);
      default -> {
        String hint = (c >= 'a' && c <= 'z') ? "; los átomos se escriben en mayúscula" : "";
        yield EngineError.at(
            ErrorCode.UNKNOWN_SYMBOL,
            prefix + "el símbolo '" + symbol + "' no forma parte del lenguaje" + hint,
            span);
      }
    };
  }
}
