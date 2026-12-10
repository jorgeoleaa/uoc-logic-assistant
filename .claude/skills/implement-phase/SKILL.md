---
name: implement-phase
description: Run the project's per-phase cycle (plan → approval → tests first → implementation → verify → domain review → PR) for a phase or sub-phase of docs/PLAN.md. Use when Jorge says "/implement-phase 1.1", "start phase 2", "implement sub-phase 1.3", etc.
argument-hint: <phase or sub-phase, e.g. 1.1>
disable-model-invocation: true
---

# /implement-phase $ARGUMENTS

You are implementing **phase $ARGUMENTS** of `docs/PLAN.md`. Follow these steps in order. Do not skip
or merge steps.

## 0. Preconditions

- `git status` is clean and you are on an up-to-date `main`.
- The previous phase/sub-phase is merged (check `git log` and `docs/ai-workflow.md`). If not, stop and
  tell Jorge.
- If no argument was given, ask which phase.

## 1. Plan (plan mode)

- Read `CLAUDE.md`, the whole phase section of `docs/PLAN.md`, every "Especificación del dominio"
  section it depends on, and the relevant ADRs in `docs/adr/`.
- Look at the bank entries for the exercise types involved (`bank/public/`, and `bank/uoc/` if it
  exists locally) to see the expected outputs.
- Propose a short plan: files/classes, test list (examples, properties, acceptance), and a list of
  **open questions** for anything the specification does not settle. Never fill a gap with a
  "usual" convention.
- Wait for Jorge's approval. Apply his corrections before continuing.

## 2. Branch

`git switch -c phase-<id>-<short-name>` (e.g. `phase-1.1-syntax`).

## 3. Tests first

- Write tests from the specification and the bank **before** the implementation:
  - example tests (JUnit 5 + AssertJ), including the acceptance tables in `docs/PLAN.md`;
  - property tests (jqwik) for every algebraic property the phase promises;
  - parameterised acceptance tests that read `bank/public/` and, if present, `bank/uoc/`, with the
    entry id and `source` in the failure message.
- Run them and confirm they fail for the right reason. Commit: `test: ...`.

## 4. Implementation

- Make the tests pass following `CLAUDE.md` conventions (records, sealed interfaces, no null,
  result values with trace, one class per rule).
- Commit in small Conventional Commits. No `Co-Authored-By`, no mention of Claude.
- **Never change `bank/`** to make a test pass. If the engine disagrees with the bank, stop and
  report it to Jorge as a candidate issue (transcription error, engine bug or erratum).

## 5. Verify

- `./mvnw verify` must pass (tests + `spotless:check`).
- Run `/verify-domain` and include its summary.

## 6. Self-review and PR

- Run the `domain-reviewer` subagent on `git diff main...HEAD`; fix every confirmed finding and
  re-run until it reports no discrepancies. Optionally run `test-auditor` on the touched packages.
- Push the branch and open a PR titled with a Conventional Commit summary. Body: the approved plan,
  what was done, test counts, `/verify-domain` summary, domain-reviewer outcome, open questions.
  No Claude attribution in the body.
- Draft the phase entry for `docs/ai-workflow.md` (plan approved, what Claude did, AI mistakes caught
  by tests or review, open questions) and leave it for Jorge to complete after merging.

Stop there: the final review and the merge are Jorge's.
