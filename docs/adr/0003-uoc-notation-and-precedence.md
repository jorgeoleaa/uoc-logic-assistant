# ADR 0003: UOC notation and operator precedence

- Status: Proposed
- Date: 2026-12-10
- Deciders: Jorge

## Context

The tool is for students of the UOC module *Lógica de enunciados* (PID_00265957, 2nd ed., 2019).
That module uses a precedence that **differs from the usual textbook one**: ∧ and ∨ share the same
priority and → associates to the left. A tool that reads `P ∧ Q ∨ R` or `P → Q → R` the usual way
gives the student wrong answers. This is also the mistake an AI assistant is most likely to make,
because the standard convention dominates its training data.

## Decision

The parser and both printers follow the module exactly:

| Priority | Connectives | Associativity |
| --- | --- | --- |
| 1 (highest) | ¬ | prefix |
| 2 | ∧ and ∨, same priority | left to right |
| 3 (lowest) | → | left to right |

- Alphabet: atoms are one uppercase letter A–Z; connectives ¬ ∧ ∨ →; internal constants ■ (theorem)
  and □ (contradiction, empty clause). No ↔ and no exclusive or: the parser rejects them in the
  default mode.
- ASCII input: `~` or `!` for ¬, `&` for ∧, `|` for ∨, `->` for →, `:.` for ∴. `v` is not
  accepted for ∨ because `V` is an atom.
- Reasoning: premises separated by commas, conclusion after ∴; zero premises means a theorem
  candidate.
- Two printing modes: canonical (minimum parentheses under these priorities, no outer ones) and
  fully parenthesised.
- Acceptance cases are the table in `docs/PLAN.md` ("Casos de aceptación del parser"). They are
  written as tests before the parser exists.

## Consequences

- Formulas that look identical in a standard tool can have different meanings here. The README and
  the UI must say so.
- The canonical printer must keep parentheses that a standard printer would drop, such as
  `P ∧ (Q ∨ R)`, and may drop some that a standard printer would keep, such as `(P → Q) → R`
  printed as `P → Q → R`.
- The `domain-reviewer` treats any deviation from this table as a blocking finding.

## Amendment (sub-phase 1.1)

Points the specification left open. Claude decided them with its recommendation, because Jorge asked
for all phases to be implemented in one go; he reviews them afterwards.

- `■` and `□` are accepted in input. There is no ASCII alias.
- `[ ]` and `{ }` are rejected (`UNSUPPORTED_BRACKET`), with a message saying to use parentheses.
- There is only the default mode. `↔`, `<->`, `⇔`, `⊕` and `⊻` are rejected
  (`UNSUPPORTED_CONNECTIVE`), with a hint on how to write them.
- The parse trace lists each grouping by priority and every pair of unnecessary parentheses, with
  its columns.
- The parenthesized printing wraps every compound operand, including a negation under a negation:
  `¬(¬P)`.
- Premises are separated by commas only.
