# ADR 0004: Result, step and error-code types

- Status: Proposed
- Date: 2026-12-10
- Deciders: Jorge

## Context

ADR 0002 makes every engine operation return its result together with its trace, and leaves the
exact types to sub-phase 1.0. The five engine blocks (syntax, semantics, normal forms, resolution,
natural deduction) must share them, and Phase 3 (explanations and hints) must be able to read a
trace without re-running the algorithm.

Two kinds of "wrong" have to be told apart:

- the input cannot be processed at all, for example `P ∧ ∧ Q`;
- the input is processed and the answer reports problems, for example a proof with a wrong line.
  That proof is still a valid input for the verifier.

## Decision

Package `dev.jorgeolea.logic.trace` in `logic-core`:

- **`Result<T>`** is a `sealed interface` with two records:
  - `Ok(value, steps)`: the input was processed. An invalid proof is an `Ok` whose verdict lists the
    wrong lines.
  - `Failed(errors, steps)`: the input could not be processed. It needs at least one error, and it
    keeps the steps done before the failure.

  `map` and `flatMap` chain operations. `flatMap` concatenates the traces in order, and a failure
  short-circuits. The monad laws are property tests.
- **`Step`** is a plain interface with `rule()` (the rule or law as the module writes it in a
  comment, with its references when it has any: `E→ 3, 1`, `Distributividad 5b`, `R 1, 2`) and
  `description()` (Spanish text). Neither may be null or blank. Each block declares its own
  `sealed interface …Step extends Step` with records holding structured data (formulas, line
  numbers, clauses). Phase 3 can then `switch` exhaustively within a block, and the API can still
  show any step as text.
- **`EngineError`** holds an `ErrorCode`, a Spanish message and an optional `Span`. A `Span` is a
  range of 1-based columns, used by the syntax errors of 1.1.
- **`ErrorCode`** is one enum for all blocks, and each constant has a Spanish default message.
  1.0 holds the seven minimum natural-deduction codes. Each later sub-phase adds its own codes.
- The common E→ mistake (deriving the antecedent from the consequent) uses `RULE_NOT_APPLICABLE`
  with a specific message, not a code of its own. That is what the bank already expects.
- Spanish messages are produced in `logic-core`. The API and the frontend show them as they are.
- Values never contain `null`. Lists are copied and unmodifiable.

## Alternatives considered

- **A single generic `Step` record with text fields.** It is simpler, but Phase 3 would have to
  parse text to give hints. Rejected.
- **One `sealed` hierarchy of all steps in the trace package.** Its `permits` list would have to
  change in every sub-phase. A sealed family per block gives the same exhaustiveness where it is
  needed.
- **Exceptions for invalid input.** This goes against ADR 0002 and the `CLAUDE.md` conventions.

## Consequences

- Every block's public API returns `Result<…>`, and its tests can assert on the steps.
- An acceptance test checks that every error code the propositional bank expects exists in
  `ErrorCode`. An unknown code in a new entry fails the build.
- The messages are hard-coded in Spanish. If the interface ever needs another language, the code
  stays as the key, and the message would move out of `logic-core`.
