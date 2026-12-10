package dev.jorgeolea.logic.trace;

/**
 * One step of a trace: the rule or law applied and what it did.
 *
 * <p>Each engine block declares its own {@code sealed} family of steps that extends this interface
 * (for example the law applied in a normal-form step, or a resolvent), so the explanations and
 * hints of Phase 3 can switch exhaustively over structured data. This interface holds only what
 * every step can show as text (ADR 0004).
 *
 * <p>Contract for every implementation: neither method returns {@code null} or a blank string.
 */
public interface Step {

  /**
   * The rule or law as the UOC module writes it in a comment, with its references when it has any:
   * {@code "E→ 3, 1"}, {@code "Distributividad 5b"}, {@code "R 1, 2"}.
   */
  String rule();

  /** What the step did, in Spanish, e.g. {@code "De A ∧ B se obtiene A"}. */
  String description();
}
