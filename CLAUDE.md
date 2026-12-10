# CLAUDE.md

Project memory for Claude Code. Read it at the start of every session.

## What this is

A web tool to practise the UOC module *Lógica de enunciados* (PID_00265957). An algorithmic engine
solves or checks each exercise and shows every step with the rule applied. No AI at runtime.

**Source of truth:** [`docs/PLAN.md`](docs/PLAN.md), sections "Especificación del dominio", and the
module's *Solucionario*. They override any "usual" logic convention you know. If something is not
specified there, **do not assume it: ask Jorge** (or leave an open question in `docs/ai-workflow.md`).

Current scope: propositional logic only. The predicate-logic module (PID_00265958) has extracted
exercises in `bank/uoc/predicate/` but no specification yet: do not implement anything for it
until `docs/PLAN.md` specifies it.

## Roles

Jorge decides, specifies and reviews; Claude implements, tests and self-reviews.
Jorge never delegates: architecture decisions (ADR), reviewing the extracted bank, deciding when the
engine and the *Solucionario* disagree, approving each plan, and merging.

## Stack

| Area | Choice |
| --- | --- |
| Language | Java 21 (`sealed interface` + `record`, pattern-matching `switch`) |
| Build | Maven multi-module with Maven Wrapper: `logic-core`, `logic-api`, `frontend/` (empty until Phase 5) |
| Engine | `logic-core`: pure Java, **no Spring, no runtime dependencies** (ADR 0001) |
| Tests | JUnit 5, AssertJ, jqwik (properties), PIT (mutation, Phase 4) |
| API | Spring Boot 4.2 + springdoc-openapi (Phase 2) |
| Frontend | Angular, standalone components + signals (Phase 5) |
| Formatting | Spotless with google-java-format; Prettier in `frontend/` |

## Commands

```bash
./mvnw verify                         # build, all tests, spotless:check (must pass before any commit)
./mvnw -pl logic-core test            # engine tests only
./mvnw spotless:apply                 # format everything
./mvnw -pl logic-core test -Dtest=BankSchemaTest   # validate bank/public (and bank/uoc if present)
```

On Windows use `mvnw.cmd`. Requires JDK 21.

## Domain rules you will get wrong if you rely on habit

- Precedence: `¬` (highest) > `∧` = `∨` (**same priority**, left to right) > `→` (lowest, **left
  associative**). `P ∧ Q ∨ R` is `(P ∧ Q) ∨ R`; `P ∨ Q ∧ R` is `(P ∨ Q) ∧ R`; `P → Q → R` is
  `(P → Q) → R`. See ADR 0003.
- No `↔`, no exclusive or. ASCII input: `~`/`!` ¬, `&` ∧, `|` ∨, `->` →, `:.` ∴. `v` is **not** ∨
  (`V` is an atom).
- Truth tables: values `V`/`F`; atoms in order of first appearance (premises, then conclusion);
  first row all `V`, `V` before `F`, first atom changes slowest.
- Natural deduction: referenced formulas must be free (the whole line); only accessible scopes;
  `it` never moves a formula outwards; subproofs close only with I→, I¬ or E∨.
- Resolution: one complementary pair per step; linear resolution eliminates the rightmost literal.

## Code conventions

- Base package `dev.jorgeolea.logic`. Code, identifiers, commits and docs for developers in English;
  UI texts and explanations in Spanish.
- Immutable domain: `record` and `sealed interface`. No `null` in the engine's public API (use
  `Optional` or result types).
- User errors (syntax errors, invalid proofs) are **result values**, not exceptions. Exceptions are
  for programming errors only.
- Every engine operation returns its result **with its trace of steps** (ADR 0002).
- One validator class per rule, each with its own tests. No giant `switch`.
- No algorithm is done without example tests, property tests (jqwik) and acceptance tests (bank).

## Workflow per phase or sub-phase

**Everything is done directly on `main`: never create branches or open PRs** (Jorge's decision,
2026-12-10; it overrides the "one branch and one PR per phase" of `docs/PLAN.md`).

1. Read the phase in `docs/PLAN.md` and propose a plan in plan mode.
2. Jorge approves or corrects the plan.
3. Write the tests first (from the specification and the bank) and commit them (`test: …`); then the
   implementation, in small Conventional Commits on `main`.
4. Hooks format on every edit; `./mvnw verify` must pass locally before every commit.
5. Run the `domain-reviewer` subagent on the phase's changes and fix what it finds before the last
   commit of the phase.
6. Close the phase with a `docs:` commit: its ADR if any, and its entry in `docs/ai-workflow.md`
   (plan, what was done, review findings, open questions).
7. Push only when Jorge asks. Jorge reviews the phase's commits; the Claude review workflow in
   GitHub Actions only runs on PRs, so it is idle while there are none.

The `/implement-phase <n>` skill runs steps 1–6. `/verify-domain` runs the whole bank.

## The exercise bank (`bank/`)

- `bank/public/`: original exercises, committed, run in CI. Format: [`bank/README.md`](bank/README.md).
- `bank/uoc/`: transcribed from the UOC module. **Never committed** (copyrighted). Local only.
- **Never edit an expected value in `bank/` to make a test pass.** If the engine and the bank
  disagree, stop and open an issue for Jorge: transcription error, engine bug, or erratum in the
  *Solucionario*. Never mix a bank change into an implementation commit: it goes in its own
  commit, approved by Jorge.

## Hard rules

- **Never stage or commit `materials/`, `bank/uoc/` or any PDF.** `.gitignore`, a Claude hook and a
  git pre-commit hook (`git config core.hooksPath .githooks`) enforce it. Never use `git add -f`.
- **Authorship:** commits (and PRs, if there ever are any) are authored by Jorge only. Never add a `Co-Authored-By` trailer,
  "Generated with Claude Code" lines or any mention of Claude in commits, PR titles or PR bodies.
  Attribution is disabled in `.claude/settings.json`. The use of Claude is documented only in the
  README ("How this was built") and `docs/ai-workflow.md`.
- Conventional Commits in English (`feat:`, `fix:`, `test:`, `docs:`, `chore:`, `refactor:`, `ci:`,
  `build:`).
- Do not start a phase before the previous one is merged.
