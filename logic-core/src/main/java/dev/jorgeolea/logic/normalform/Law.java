package dev.jorgeolea.logic.normalform;

/** The laws of the module's Boolean algebra table, with number and letter. */
public enum Law {
  IDEMPOTENCE_A("Idempotencia", "1a", "A ∧ A = A"),
  IDEMPOTENCE_B("Idempotencia", "1b", "A ∨ A = A"),
  DISTRIBUTIVITY_A("Distributividad", "5a", "A ∧ (B ∨ C) = (A ∧ B) ∨ (A ∧ C)"),
  DISTRIBUTIVITY_B("Distributividad", "5b", "A ∨ (B ∧ C) = (A ∨ B) ∧ (A ∨ C)"),
  INFIMUM_A("Ínfimo", "6a", "A ∧ □ = □"),
  INFIMUM_B("Ínfimo", "6b", "A ∨ □ = A"),
  SUPREMUM_A("Supremo", "7a", "A ∧ ■ = A"),
  SUPREMUM_B("Supremo", "7b", "A ∨ ■ = ■"),
  COMPLEMENT_A("Complementariedad", "8a", "A ∧ ¬A = □"),
  COMPLEMENT_B("Complementariedad", "8b", "A ∨ ¬A = ■"),
  DE_MORGAN("De Morgan", "", "¬(A ∧ B) = ¬A ∨ ¬B; ¬(A ∨ B) = ¬A ∧ ¬B"),
  INVOLUTION("Involución", "", "¬¬A = A"),
  IMPLICATION("Implicación", "", "A → B = ¬A ∨ B"),
  /** Not in the module's table: ¬■ = □ and ¬□ = ■, needed only when the input has constants. */
  NEGATED_CONSTANT("Negación de una constante", "", "¬■ = □; ¬□ = ■");

  private final String name;
  private final String letter;
  private final String scheme;

  Law(String name, String letter, String scheme) {
    this.name = name;
    this.letter = letter;
    this.scheme = scheme;
  }

  /** Name and letter as the module writes them, e.g. {@code "Distributividad 5b"}. */
  public String label() {
    return letter.isEmpty() ? name : name + " " + letter;
  }

  /** The law's scheme, e.g. {@code "A → B = ¬A ∨ B"}. */
  public String scheme() {
    return scheme;
  }
}
