# UOC Logic Assistant

A web tool to practise **propositional logic** as taught in the UOC module *Lógica de enunciados*.
An algorithmic engine solves or checks each exercise and explains every step with the rule
applied. There is no AI at runtime: results are exact and reproducible.

**Demo:** _link once deployed_ · _demo GIF: to be recorded by Jorge_

## What it does

| Screen | What you get |
| --- | --- |
| Formula editor | Symbol toolbar (¬ ∧ ∨ → ∴), ASCII input, live validation with the error column marked, the fully parenthesized reading |
| Truth tables | The UOC format (V/F, atoms in order of appearance), classification, validity with counterexamples, inconsistent premises, equivalence of two formulas |
| Normal forms | CNF and DNF step by step, naming each Boolean law and highlighting what changed |
| Resolution | General, linear (with backtracking) and set-of-support strategies, pure literal and subsumption, an inverted tree with □ at the bottom, and a checker for your own refutation |
| Natural deduction | A line-by-line proof editor with subproof levels, the 9 basic rules or the full set (derived rules, deductive equivalences, theorems), a verdict per line |
| Hints | Three levels for normal forms, resolution and natural deduction: the approach, the rule, then the exact lines. Every hint is checked by the engine before it is shown |
| Examples | Original exercises to try without typing |

## A note on notation

This tool follows the **UOC precedence**, which is not the usual one:
`¬` binds tightest, then `∧` and `∨` **with the same priority** (left to right), then `→`
(**left-associative**). So `P ∧ Q ∨ R` means `(P ∧ Q) ∨ R`, `P ∨ Q ∧ R` means `(P ∨ Q) ∧ R`, and
`P → Q → R` means `(P → Q) → R`. See [ADR 0003](docs/adr/0003-uoc-notation-and-precedence.md).

ASCII input: `~` or `!` for ¬, `&` for ∧, `|` for ∨, `->` for →, `:.` for ∴.

## Architecture

```mermaid
flowchart LR
  user([Student]) --> web["frontend/<br/>Angular 21, signals"]
  web -- "JSON /api/*" --> api["logic-api<br/>Spring Boot 4.2"]
  api --> core["logic-core<br/>pure Java 21 engine"]
  bank[("bank/public<br/>reference exercises")] -. acceptance tests .-> core
  bench["logic-bench<br/>JMH"] -. measures .-> core
```

| Module | Role |
| --- | --- |
| `logic-core` | The engine, in pure Java 21 with no framework and no runtime dependencies ([ADR 0001](docs/adr/0001-engine-without-spring.md)). Every operation returns its result with a trace of steps ([ADR 0002](docs/adr/0002-mandatory-trace.md)); user errors are values, not exceptions ([ADR 0004](docs/adr/0004-result-step-and-error-codes.md)) |
| `logic-api` | A thin REST layer: limits (input length, atoms, resolution steps, timeout), RFC 9457 problem details with Spanish explanations, OpenAPI at `/swagger-ui.html`, health at `/actuator/health` |
| `frontend/` | Angular standalone components with signals, one service per API area, a common error interceptor |
| `logic-bench` | JMH benchmarks used to set the limits |
| `bank/public/` | Original reference exercises, run in CI |

## Run it

With Docker:

```bash
docker compose up --build      # app on http://localhost:8000, API on http://localhost:8081
```

Without Docker (JDK 21 and Node 22):

```bash
./mvnw verify                                   # build and all backend tests (Windows: mvnw.cmd)
java -jar logic-api/target/logic-api-*.jar      # API on :8080
cd frontend && npm ci --legacy-peer-deps && npm start   # app on :4200, proxies /api to :8080
```

## How it is tested

The main risk of an engine written with an AI is that its own tests confirm its own mistakes. So
the reference cases do not come from the AI, and independent algorithms watch each other:

- **Acceptance tests from the course's worked solutions.** The module's exercises were transcribed
  into a local bank (not published: the material is copyrighted) and the engine must give the same
  answers. `bank/public/` holds original exercises in the same format, which CI runs.
- **Cross properties (jqwik).** Resolution reaches □ exactly when the truth table says the
  argument is valid; CNF and DNF are equivalent to their input; printing and parsing round-trip;
  adding correct iteration lines keeps a proof valid; every hint passes the checker.
- **Mutation testing (PIT)** on `logic-core`: 74 % of 1361 mutants detected, 84 % test strength.
- **Component tests** (Vitest) and a **Playwright E2E** test of the natural-deduction flow.
- **Numbers:** about 1 230 engine tests (including parameterized and property cases), 32 API
  tests, 20 component tests.

## How this was built with Claude Code

_Drafted by Claude; to be reviewed and signed by Jorge._

### Who does what

Jorge decides, specifies and reviews; Claude implements, tests and reviews its own work. Jorge
never delegates the architecture decisions (the ADRs), the review of the transcribed exercise bank,
the call when the engine and the official solutions disagree, the approval of each plan, and the
push.

Each phase follows the same cycle, written in [`CLAUDE.md`](CLAUDE.md):

1. Claude reads the phase in [`docs/PLAN.md`](docs/PLAN.md) and proposes a plan; Jorge approves it.
2. Tests first, from the specification and the bank, committed as `test:`.
3. The implementation in small Conventional Commits; `./mvnw verify` must pass before each one.
4. The `domain-reviewer` subagent reviews the phase; its findings are fixed.
5. A `docs:` commit closes the phase with its entry in [`docs/ai-workflow.md`](docs/ai-workflow.md):
   the plan, what was done, the review findings and the open questions.

### What is in `CLAUDE.md` and `.claude/`

- [`CLAUDE.md`](CLAUDE.md): the project memory. Above all, the domain rules an AI gets wrong by
  habit (the UOC precedence, the truth-table row order, which subproofs a rule may cite), and the
  hard rules (never commit the course material, never change an expected value in the bank to make
  a test pass).
- [`.claude/agents/`](.claude/agents): `domain-reviewer`, which checks the logic against the
  specification, and `test-auditor`, which looks for weak tests and missing cases.
- [`.claude/skills/`](.claude/skills): `/implement-phase` runs the cycle above; `/verify-domain`
  runs the whole bank and groups the failures.
- [`.claude/hooks/`](.claude/hooks): format every edited file, and block any attempt to stage the
  course material.

### Real cases from the log

- **The UOC precedence, twice.** Claude's own tests wrote `S ∨ ¬P ∧ ¬Q` meaning `S ∨ (¬P ∧ ¬Q)`,
  and later expected the hint `¬P ∨ Q ∧ R` for `¬P ∨ (Q ∧ R)`. Under the UOC rules both read the
  other way. The engine was right and the tests were wrong; the acceptance cases written before the
  parser caught it.
- **A cross property found a resolution bug.** When the conclusion is a theorem, the set of support
  is empty and the check for inconsistent premises was skipped, so resolution and truth tables
  disagreed. The property "resolution reaches □ iff the table says valid" failed until it was fixed.
- **The domain reviewer found a natural-deduction bug the tests missed.** A hypothesis at the same
  level as the previous line silently closed the previous subproof without any rule. The fix: two
  consecutive subproofs may only close together with E∨.
- **An erratum in the official solutions.** In one exercise the solutions derive a formula with I¬
  where the rule gives its double negation, with E¬ missing. The engine follows the specification;
  the case is skipped with the reason written down until Jorge decides.

### Figures

| Phase | Commits |
| --- | --- |
| 0 and 1.0: setup, exercise bank, trace types | 11 |
| 1.1 to 1.3: syntax, semantics, normal forms | 12 |
| 1.4: resolution | 4 |
| 1.5a and 1.5b: natural deduction | 7 |
| Domain review of phase 1, and 2: REST API | 6 |
| 3: hints | 6 |
| 4: quality (coverage, mutation, benchmark) | 5 |
| 5: frontend | 5 |
| 6: deployment and this README | see the history |

Approximate cost of Claude usage: _to be filled in by Jorge._

## Course material

The UOC course material is copyrighted and is **not** included in this repository. The exercises in
`bank/public/` are original.

## License

[MIT](LICENSE)
