# ADR 0002: Every engine operation returns a trace

- Status: Proposed
- Date: 2026-12-10
- Deciders: Jorge

## Context

The tool must *teach*: explain every step with the rule or law applied, give graded hints and
produce precise error messages. All of that needs to know how a result was obtained, not just the
result. There are five engine blocks (syntax, semantics, normal forms, resolution, natural
deduction) and the explanations and hints (Phase 3) must work the same way for all of them.

## Decision

Every public engine operation returns a result value that carries:

1. the result (or the user errors, as values, when the input is invalid), and
2. the **ordered list of steps** that produced it, each naming the rule or law applied (for
   example "Distributividad 5b" or "E→ 3, 1") and the part of the input it acted on.

The five blocks share the same step and result types. Their exact design (`Step`, `Result<T>`,
error codes) is sub-phase 1.0 and will get its own ADR.

User errors (syntax errors, invalid proofs) are values inside the result, never exceptions.
Exceptions are reserved for programming errors.

## Consequences

- Explanations, hints and the frontend's step-by-step views are built from traces only, without
  re-running algorithms.
- Tests can assert the steps, not only the final answer. The `test-auditor` checks this.
- Some overhead in memory and code for every algorithm. This is acceptable given the input size
  limits (10 atoms by default).
