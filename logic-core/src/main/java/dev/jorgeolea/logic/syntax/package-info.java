/**
 * Syntax of the UOC propositional language: lexer, AST, parser and printers (ADR 0003).
 *
 * <p>Priorities: ¬ (highest, prefix); ∧ and ∨ with the same priority, left to right; → (lowest),
 * left to right.
 */
package dev.jorgeolea.logic.syntax;
