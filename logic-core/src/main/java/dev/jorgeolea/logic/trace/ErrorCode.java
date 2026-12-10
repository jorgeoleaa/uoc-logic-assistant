package dev.jorgeolea.logic.trace;

/**
 * Codes of the user errors the engine reports. Each block adds its own codes in its sub-phase; the
 * natural-deduction codes are the minimum list of "Especificación del dominio".
 *
 * <p>The default message is the Spanish text shown when there is no more specific reason.
 */
public enum ErrorCode {
  /** Syntax: a token where the grammar expects something else (the end of input counts). */
  UNEXPECTED_TOKEN("Hay un símbolo fuera de lugar"),
  /** Syntax: a character outside the alphabet. */
  UNKNOWN_SYMBOL("El símbolo no forma parte del lenguaje"),
  /** Syntax: ↔ or exclusive or, which the module does not use. */
  UNSUPPORTED_CONNECTIVE("El módulo no usa esa conectiva"),
  /** Syntax: square brackets or braces; only parentheses group. */
  UNSUPPORTED_BRACKET("Solo se pueden usar paréntesis para agrupar"),
  /** Semantics: more atoms than the configured limit. */
  TOO_MANY_ATOMS("El enunciado tiene demasiados átomos para calcular su tabla"),
  /** The rule does not apply to the referenced lines (wrong shape, or E→ used backwards). */
  RULE_NOT_APPLICABLE("La regla no se puede aplicar a las líneas indicadas"),
  /** A referenced formula is only part of a line, not the whole line. */
  NOT_FREE("El enunciado no aparece libre: hay que usar la línea entera"),
  /** A referenced line is in a closed subproof or in an inner scope. */
  INACCESSIBLE_REFERENCE("La línea indicada no es accesible desde este ámbito"),
  /** References are missing or extra. */
  WRONG_REFERENCES("Faltan o sobran referencias"),
  /** A subproof is closed by a rule that cannot close it, or not where it must be. */
  BAD_SUBPROOF_CLOSE("La subdeducción está mal cerrada"),
  /** The rule is a derived rule, ED or TE and the verifier is in basic mode. */
  RULE_NOT_ALLOWED("Regla no permitida en este modo"),
  /** The conclusion does not appear in the main scope. */
  CONCLUSION_NOT_REACHED("La conclusión no se alcanza en el ámbito principal");

  private final String defaultMessage;

  ErrorCode(String defaultMessage) {
    this.defaultMessage = defaultMessage;
  }

  /** The Spanish message used when no more specific reason is given. */
  public String defaultMessage() {
    return defaultMessage;
  }
}
