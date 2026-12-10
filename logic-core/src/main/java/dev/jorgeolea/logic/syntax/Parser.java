package dev.jorgeolea.logic.syntax;

import dev.jorgeolea.logic.trace.EngineError;
import dev.jorgeolea.logic.trace.ErrorCode;
import dev.jorgeolea.logic.trace.Result;
import dev.jorgeolea.logic.trace.Step;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Recursive-descent parser with the UOC priorities.
 *
 * <pre>
 * argument    := [implication (',' implication)*] '∴' implication END
 * formula     := implication END
 * implication := junction ('→' junction)*            left to right
 * junction    := unary (('∧' | '∨') unary)*          left to right, same priority
 * unary       := '¬' unary | primary
 * primary     := ATOM | '■' | '□' | '(' implication ')'
 * </pre>
 *
 * <p>The trace lists each grouping in reading order and, after it, every pair of parentheses the
 * priorities make unnecessary.
 */
public final class Parser {

  private static final String OPERAND = "un átomo o '('";

  private final List<Token> tokens;
  private final List<Step> steps = new ArrayList<>();
  private final Map<Formula, List<Token[]>> parentheses = new IdentityHashMap<>();
  private int position;

  private Parser(List<Token> tokens) {
    this.tokens = tokens;
  }

  /** Parses one formula. */
  public static Result<Formula> parseFormula(String input) {
    return Lexer.tokenize(input).flatMap(tokens -> new Parser(tokens).formula());
  }

  /** Parses an argument {@code A1, …, An ∴ B} (zero premises allowed). */
  public static Result<Argument> parseArgument(String input) {
    return Lexer.tokenize(input).flatMap(tokens -> new Parser(tokens).argument());
  }

  private Result<Formula> formula() {
    try {
      Formula f = implication(TokenKind.END);
      expect(TokenKind.END, "una conectiva o el final de la entrada");
      reportRedundant(f, null, false);
      return Result.ok(f, steps);
    } catch (SyntaxError e) {
      return Result.failed(List.of(e.error), steps);
    }
  }

  private Result<Argument> argument() {
    try {
      List<Formula> premises = new ArrayList<>();
      if (peek().kind() != TokenKind.THEREFORE) {
        premises.add(implication(TokenKind.COMMA));
        while (peek().kind() == TokenKind.COMMA) {
          position++;
          premises.add(implication(TokenKind.COMMA));
        }
        expect(TokenKind.THEREFORE, "una conectiva, ',' o '∴'");
      } else {
        position++;
      }
      Formula conclusion = implication(TokenKind.END);
      expect(TokenKind.END, "una conectiva o el final de la entrada");
      for (Formula premise : premises) {
        reportRedundant(premise, null, false);
      }
      reportRedundant(conclusion, null, false);
      return Result.ok(new Argument(premises, conclusion), steps);
    } catch (SyntaxError e) {
      return Result.failed(List.of(e.error), steps);
    }
  }

  private Formula implication(TokenKind context) {
    Formula left = junction(context);
    while (peek().kind() == TokenKind.IMPLIES) {
      position++;
      left = group(new Implies(left, junction(context)));
    }
    return left;
  }

  private Formula junction(TokenKind context) {
    Formula left = unary();
    while (peek().kind() == TokenKind.AND || peek().kind() == TokenKind.OR) {
      TokenKind op = tokens.get(position++).kind();
      Formula right = unary();
      left = group(op == TokenKind.AND ? new And(left, right) : new Or(left, right));
    }
    return left;
  }

  private Formula group(Binary formula) {
    steps.add(new ParseStep.Grouping(formula));
    return formula;
  }

  private Formula unary() {
    if (peek().kind() == TokenKind.NOT) {
      position++;
      return new Not(unary());
    }
    return primary();
  }

  private Formula primary() {
    Token token = tokens.get(position);
    switch (token.kind()) {
      case ATOM -> {
        position++;
        return new Atom(token.text().charAt(0));
      }
      case TOP -> {
        position++;
        return new Top();
      }
      case BOTTOM -> {
        position++;
        return new Bottom();
      }
      case LEFT_PAREN -> {
        position++;
        Formula inner = implication(TokenKind.RIGHT_PAREN);
        Token close = expect(TokenKind.RIGHT_PAREN, "una conectiva o ')'");
        parentheses.computeIfAbsent(inner, k -> new ArrayList<>()).add(new Token[] {token, close});
        return inner;
      }
      default -> throw unexpected(token, OPERAND);
    }
  }

  private Token peek() {
    return tokens.get(position);
  }

  private Token expect(TokenKind kind, String expected) {
    Token token = tokens.get(position);
    if (token.kind() != kind) {
      throw unexpected(token, expected);
    }
    position++;
    return token;
  }

  private static SyntaxError unexpected(Token token, String expected) {
    return new SyntaxError(
        EngineError.at(
            ErrorCode.UNEXPECTED_TOKEN,
            "columna "
                + token.span().start()
                + ": se esperaba "
                + expected
                + " y se encontró "
                + token.describe(),
            token.span()));
  }

  /** Walks the tree and reports the parentheses that the canonical printing would not need. */
  private void reportRedundant(Formula f, Formula parent, boolean left) {
    List<Token[]> pairs = parentheses.getOrDefault(f, List.of());
    boolean needed = parent != null && Printer.needsParentheses(parent, f, left);
    // pairs are stored innermost first; a needed formula keeps its innermost pair.
    for (int i = needed ? 1 : 0; i < pairs.size(); i++) {
      steps.add(new ParseStep.RedundantParentheses(pairs.get(i)[0].span(), pairs.get(i)[1].span()));
    }
    switch (f) {
      case Not n -> reportRedundant(n.operand(), n, false);
      case Binary b -> {
        reportRedundant(b.left(), b, true);
        reportRedundant(b.right(), b, false);
      }
      default -> {}
    }
  }

  /** Internal control flow for the first syntax error; never escapes the parser. */
  private static final class SyntaxError extends RuntimeException {
    private final transient EngineError error;

    SyntaxError(EngineError error) {
      super(error.message(), null, false, false);
      this.error = error;
    }
  }
}
