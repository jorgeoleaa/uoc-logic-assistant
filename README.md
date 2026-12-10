# UOC Logic Assistant

A web tool to practise **propositional logic** as taught in the UOC module *Lógica de enunciados*.
An algorithmic engine solves or checks each exercise and explains every step with the rule
applied. There is no AI at runtime: results are exact and reproducible.

> **Status:** Phase 0 (project setup). The engine is not implemented yet. See [`docs/PLAN.md`](docs/PLAN.md).

## Features (MVP)

- Well-formedness checking, redundant parentheses and reading order under the UOC priorities
- Truth tables; classification as tautology, antinomy or contingent
- Validity of arguments with counterexamples and detection of inconsistent premises
- Equivalence of formulas
- CNF and DNF step by step, naming each Boolean law
- Resolution: general method, linear resolution with backtracking, set of support, pure literal and
  subsumption
- Natural deduction checker: the 9 basic rules, derived rules, deductive equivalences and theorems,
  with a "basic rules only" mode
- Algorithmic hints

## A note on notation

This tool follows the **UOC precedence**, which is not the usual one:
`¬` binds tightest, then `∧` and `∨` **with the same priority** (left to right), then `→`
(**left-associative**). So `P ∧ Q ∨ R` means `(P ∧ Q) ∨ R`, `P ∨ Q ∧ R` means `(P ∨ Q) ∧ R`, and
`P → Q → R` means `(P → Q) → R`. See [ADR 0003](docs/adr/0003-uoc-notation-and-precedence.md).

ASCII input: `~` or `!` for ¬, `&` for ∧, `|` for ∨, `->` for →, `:.` for ∴.

## Architecture

| Module | Role |
| --- | --- |
| `logic-core` | Pure Java 21 engine, no framework ([ADR 0001](docs/adr/0001-engine-without-spring.md)); every operation returns a trace ([ADR 0002](docs/adr/0002-mandatory-trace.md)) |
| `logic-api` | Spring Boot REST API, thin controllers over the engine (Phase 2) |
| `frontend/` | Angular app (Phase 5) |
| `bank/public/` | Original reference exercises, run in CI |

## Build

Requires JDK 21.

```bash
./mvnw verify        # Windows: mvnw.cmd verify
```

## How this was built with Claude Code

This project is built with Claude Code under human control: Jorge specifies, approves each plan,
reviews and merges; Claude implements, tests and self-reviews. The workflow lives in the repo:
[`CLAUDE.md`](CLAUDE.md), [`.claude/`](.claude) (skills, subagents, hooks) and the log in
[`docs/ai-workflow.md`](docs/ai-workflow.md). The full write-up comes in Phase 6.

## Course material

The UOC course material is copyrighted and is **not** included in this repository. The exercises in
`bank/public/` are original.

## License

[MIT](LICENSE)
