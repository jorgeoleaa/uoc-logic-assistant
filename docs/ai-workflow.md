# AI workflow log

How this project is built with Claude Code, phase by phase. Jorge decides, specifies and reviews;
Claude implements, tests and self-reviews. This log is the evidence: what was delegated, what was
decided by a human, and which AI mistakes were caught, and how.

Template for each phase:

```markdown
## Phase N: <name>

- **Branch / PR:** <link>
- **Approved plan:** <summary, or link to the PR description>
- **What Claude did:** <files, tests, numbers>
- **What Jorge corrected or decided:** <plan corrections, open questions answered, bank disputes>
- **AI mistakes caught:** <mistake → caught by (test / property / domain-reviewer / CI review / Jorge) → fix>
- **Approximate cost:** <tokens or €, session count>
- **Lessons:** <what to change in CLAUDE.md, skills or agents>
```

## Phase 0: repository, Claude configuration and exercise bank

- **Branch / PR:** none, committed straight to `main`. One branch and one PR per phase starts in Phase 1.
- **Approved plan:** Claude presented a short plan. Jorge approved it with three changes: use Java 21 as
  if it were installed (local JDK is 8/11, so the build was not run locally in this phase); create
  the project in the subfolder `uoc-logic-assistant/`; extract the exercises of **both** modules
  (propositional PID_00265957 and predicate PID_00265958).
- **What Claude did:**
  - Maven multi-module (`logic-core`, `logic-api`), Maven Wrapper, Spotless, CI workflow, Claude
    review workflow.
  - `CLAUDE.md`, the skills `/implement-phase` and `/verify-domain`, the subagents `domain-reviewer`
    and `test-auditor`, and hooks (format on edit; block staging of UOC material) plus a git
    pre-commit hook.
  - ADR 0001–0003, drafted as *Proposed*.
  - Bank reader and schema tests in `logic-core` (test scope), written before the reader.
  - `bank/uoc/` transcribed from the PDFs read as page images (local only): 201 propositional entries
    (exercises 1–23 plus worked examples from the text) and 171 predicate entries (exercises 1–21),
    with `INDEX.md` and a 10 % random sample. 52 entries carry a `review` note (likely errata or
    transcription doubts); nothing was "fixed".
  - Propositional entries cross-checked with a throwaway evaluator using the UOC precedence (truth
    values, validity, equivalences, CNF/DNF, each resolvent, each proof line entailed in its scope).
  - `bank/public/` with 36 original propositional exercises covering the seven types, expected values
    computed with the same evaluator.
  - A Python mirror of `BankValidator` was run over all entries (0 problems), because the Java tests
    could not run without JDK 21.
  - Later, Jorge allowed installing JDK 21 (Temurin 21.0.13.1, next to the existing 8 and 11) and
    asked to force it only for this project: a user-level `~/.mavenrc` / `mavenrc_pre.cmd` sets
    `JAVA_HOME` only inside this folder, and `maven-enforcer-plugin` fails the build on any other
    JDK. First real `./mvnw verify`: 443 tests green.
- **Decisions Claude could not take (open questions for Jorge):** see the "Open questions" section of
  `bank/README.md`. They cover the YAML schema per type, the text format of a resolution, the error
  code names, and how to represent predicate logic until it is specified.
- **What Jorge corrected or decided:** _to be completed by Jorge._
- **AI mistakes caught:** _to be completed after reviewing the 10 % sample against the PDF._ Caught by
  Claude itself during extraction: the PDF text layer drops proof lines where label and formula merge
  (exercise 11d, line 13), so every proof was checked against the page image; a first version of the
  UOC-material hook also blocked commits whose message mentioned the folder names. Caught by the
  first real build: google-java-format 1.37.0 crashed inside Spotless (internal error on every file), so
  it was moved to 2.0.0 and the test sources were reformatted; the first build commit had left out
  `pom.xml`, the wrapper scripts and `logic-core/src/main` (fixed in a follow-up commit).
- **Approximate cost:** _to be completed._
- **Lessons:** _to be completed._

## Phase 1.0: trace types

- **Branch / PR:** none. Jorge asked to work directly on `main`, with no branches or PRs, overriding
  the branch-per-phase rule of `docs/PLAN.md`.
- **Approved plan:** `Result<T>` (`Ok` / `Failed`), `Step`, `EngineError`, `ErrorCode` and `Span` in
  `dev.jorgeolea.logic.trace`. Jorge accepted Claude's recommendations on the four open questions:
  - keep the seven error codes the bank already uses;
  - the E→ mistake is `RULE_NOT_APPLICABLE` with a specific reason;
  - a sealed step family per block;
  - Spanish messages generated in `logic-core`.
- **What Claude did:**
  - tests first: 50 new tests, including 6 jqwik properties (the monad laws and the order in which
    traces are concatenated) and an acceptance test that every error code in the bank exists;
  - then the implementation, and ADR 0004.
- **What Jorge corrected or decided:** no branches; work on `main`.
- **AI mistakes caught:** the jqwik class was first named `ResultProperties`. Surefire's default
  includes would have skipped it silently. Renamed to `ResultPropertiesTest` before the first run.
  The `domain-reviewer` (run as a general agent with the project's definition, because the session
  was opened in the parent folder) found three minor issues, all fixed:
  - the Javadoc of `CONCLUSION_NOT_REACHED` said "last line", but the specification only requires
    the conclusion to appear in the main scope;
  - the bank acceptance test could pass without checking anything;
  - `Step.rule()` left out the references that ADR 0002 shows (`E→ 3, 1`).

  Open question for 1.5a: is a reference to a line that does not exist, or to a later line,
  `WRONG_REFERENCES` or `INACCESSIBLE_REFERENCE`?
- **Approximate cost:** _to be completed._
- **Lessons:** property-test classes must end in `Test`, or the Surefire includes must be changed.

## Phase 1.1: syntax

- **Approved plan:** Jorge did not answer the six open questions. He asked Claude to implement every
  phase at once and review afterwards, so Claude applied its own recommendations. They are written
  in ADR 0003 (amendment).
- **What Claude did:**
  - tests first: the precedence acceptance table, 13 erroneous inputs with columns and 4 argument
    errors, ASCII aliases, the parse trace and 4 jqwik properties (round-trip of both printings, a
    canonical form with no unnecessary parentheses);
  - bank acceptance: 237 entries. The 68 `parse` entries match on verdict and printings, and every
    other formula in the bank parses;
  - then the lexer, the AST (`sealed interface Formula`), the recursive-descent parser and the
    printers.
- **What Jorge corrected or decided:** _pending review._
- **AI mistakes caught:** none by the tests; everything passed on the first run.
- **Open questions from the domain review:** lexical errors (a symbol outside the alphabet) give the
  column and the symbol, with a hint, but not "se esperaba …". Should they follow the parser's
  format too?

## Phase 1.2: semantics

- **What Claude did:**
  - tests first: atom and row order, values of the connectives, the effect of UOC precedence, the
    order of intermediate columns, classification, constants, the atom limit (`TOO_MANY_ATOMS`) and
    6 jqwik properties;
  - bank acceptance: 37 entries (truth tables, validity, equivalence). For `uoc` entries the
    counterexamples only have to include those the solucionario lists;
  - then `Semantics`, `TruthTable`, `ValidityVerdict` and `EquivalenceVerdict`.
- **Decisions not in the specification:**
  - the equivalence table puts the left formula's atoms first;
  - the distinguishing interpretation is the first row that differs;
  - intermediate columns of equal complexity follow the order in which they appear.
- **AI mistakes caught:** the property "the first row is all V" failed on formulas without atoms
  (`■`), whose only row is empty. It was a mistake in the test, not in the engine, and was fixed in
  its own commit.

## Phase 1.3: normal forms

- **What Claude did:**
  - tests first: the bank cases, the five steps in order, each law with its letter, simplification
    with constants, the clausal form and 4 jqwik properties (equivalent, in the requested form,
    stable, prints back to the same formula);
  - then `NormalForms`, `NormalForm`, `Clause`, `Literal` and `Law`.
- **Decisions not in the specification:**
  - The solucionario does not fix the order of literals and clauses, and sometimes writes `Q ∧ S`
    where the steps give `S ∧ Q`. The bank acceptance compares results as sets of clauses, and also
    checks that they are equivalent by truth table.
  - Absorption is not applied, because step 5 does not list it. The solucionario agrees: it writes
    `Q ∨ (Q ∧ S)`.
  - Distributivity rewrites the right operand first, as the law is written: A ∨ (B ∧ C).
  - `¬■ = □` and `¬□ = ■` are not in the module's table. They appear in the trace as "Negación de una
    constante".
  - A normal form is printed with each clause in parentheses when there are several, as the
    solucionario writes it. The canonical printing would drop them under the UOC priorities.
- **AI mistakes caught:** a first draft of step 5 was convoluted. It was rewritten before the first
  run, and the tests passed.

## Phase 1.4: resolution

- **What Claude did:**
  - tests first: the resolution rule, the three strategies, backtracking, pure literal and
    subsumption, the checker's error codes, and 2 cross properties: every strategy agrees with the
    truth table, and every derivation the engine writes passes the checker;
  - bank acceptance: the verdict of each entry, its clause set (compared as sets) and that **every
    solucionario derivation passes the checker**;
  - then `Resolution`, `Resolver`, `ResolutionChecker`, `DerivationLine` and `ResolutionStep`.
- **Decisions not in the specification:**
  - In linear resolution the laterals are tried among the clauses of S first, left to right, and
    then among the earlier trunk clauses. The module's tree in the text example (p. 68) uses an
    earlier trunk clause before an S clause in its last step. The engine finds another tree, also
    correct, and the checker accepts both.
  - The checker accepts a resolvent written with a repeated literal and simplified on its own `↓ i`
    line, or written already simplified. The solucionario does both.
  - In linear mode the first reference of `R i, j` is the trunk clause, as in the module, and after
    the first step it must be the previous line.
  - Before searching, the clause set drops tautologies and repeated clauses. Inconsistent premises
    are detected with the premises' clauses before any simplification.
  - There is a search limit (`RESOLUTION_LIMIT`, 20 000 clauses or nodes).
- **AI mistakes caught:**
  - the cross property found that a conclusion which is a theorem leaves the support set empty, and
    the inconsistency check was skipped;
  - with the support set, a verdict that was valid only because the premises were inconsistent came
    with a derivation that did not reach □;
  - a checker test had a line that was not even a resolvent.

## Phase 1.5a: natural deduction, basic rules

- **What Claude did:** tests first (the format, each of the 9 rules with the module's misuses,
  scopes, subproof closing, the conclusion in the main scope, derived rules refused in `basic`
  mode, and bank acceptance of the 58 `basic` entries). Then `ProofParser`, `ProofContext` (the
  scope model), one `RuleValidator` class per rule and `ProofVerifier`.
- **Decisions not in the specification:**
  - A hypothesis at the same level as the previous line opens a sibling subproof (the second case
    of E∨). E∨ takes the last closed subproof and the sibling that ended right before it.
  - I→ and I¬ require B (and ¬B) to be lines **directly** in the subproof being closed, as the
    module does with `it`; an outer line has to be iterated in first.
  - NOT_FREE is given when the formula the rule needs appears only inside a referenced line (I∧,
    `it`, the antecedent of E→); otherwise RULE_NOT_APPLICABLE.
  - A line that leaves a subproof without I→, I¬ or E∨ gets BAD_SUBPROOF_CLOSE, in addition to
    any inaccessible reference.
- **Open question for Jorge:** the error codes of the `bank/uoc` entries 12a–12g are still a
  proposal (their `review` field). The verifier gives at least those codes at those lines.

## Phase 1.5b: natural deduction, full mode

- **What Claude did:**
  - tests first: each derived rule accepted in `full` mode and refused in `basic` mode, the 7
    deductive equivalences in both directions and on subformulas, theorems by tautology, and bank
    acceptance of the 20 `full` entries;
  - then one validator per derived rule, `EquivalenceRule` (every one-step rewrite of a
    subformula) and `TheoremRule`.
- **Decisions not in the specification:**
  - **MT, SD, QS and Res treat A and ¬A as complementary in both directions.** The solucionario
    writes C from ¬C → ¬S and S (MT, uoc-14b) and ¬C from ¬A ∨ ¬C and A (SD), where the strict
    scheme gives ¬¬C or needs ¬¬A. The `review` fields of those entries asked Jorge to decide;
    Claude's recommendation, applied here, is to accept it as the solucionario does.
  - SD works on either disjunct; Res eliminates one complementary pair and accepts either order
    of the remaining disjuncts.
- **Change to 1.5a:** the references of I→, I¬ and E∨ only need to be accessible from the
  subproof (in it or in an enclosing scope). uoc-14f uses I¬ with ¬B from the enclosing scope,
  so the stricter rule of 1.5a contradicted the solucionario.
- **AI mistakes caught by the tests:**
  - a test wrote S ∨ ¬P ∧ ¬Q meaning S ∨ (¬P ∧ ¬Q). Under the UOC precedence it is
    (S ∨ ¬P) ∧ ¬Q;
  - a `@CsvSource` with real line breaks;
  - a Python edit that silently did not apply after Spotless had reformatted the file, so the new
    validators were not registered.
- **Discrepancy for Jorge (engine vs solucionario):** in uoc-13d-1, line 11, the solucionario gets
  S ∨ (L → E) with I¬ 2, 9, 10. I¬ gives ¬¬(S ∨ (L → E)), and E¬ is missing. The engine follows
  the specification. The bank test skips this entry and says why, until Jorge decides whether it
  is an erratum (and the bank gets its own commit) or I¬ should also give A from hypothesis ¬A.

## Phase 1: domain review (1.2 to 1.5b)

The `domain-reviewer` agent ran on the commits from 1.2 to 1.5b. It found no major error in
semantics or normal forms, and reported:

- **major, fixed:** a hypothesis at the same level as the previous line closed the previous
  subproof without any rule, even when no E∨ followed. Now two consecutive subproofs only close
  together with E∨ (BAD_SUBPROOF_CLOSE otherwise), and a third consecutive one is refused.
- **minor, fixed:** E∨ accepted any accessible line as the end of a case. It now requires the last
  line of each subproof ("acaba en C"). The 1.5b relaxation is kept only for I¬, where uoc-14f
  supports it. B of I→ must be inside the subproof.
- **minor, fixed:** the resolution checker accepted a tautological resolvent, which the
  specification says is discarded.
- **minor, fixed:** linear resolution tried C0 twice as a lateral (once from S and once as an
  earlier trunk clause). The verdict was unaffected, but the trace was repetitive.
- **minor, open question for Jorge:** step 5 of the normal forms (idempotence) does not merge
  clauses that differ only in the order of their literals: (P ∨ Q) ∧ (Q ∨ P) keeps both. Step 5
  does not list commutativity. Should the engine merge them?

**To ratify (Jorge):**

- MT, SD, QS and Res with implicit double negation;
- I¬ with B or ¬B from an enclosing scope;
- the uoc-13d-1 erratum.

## Phase 2: REST API

- **What Claude did:**
  - MockMvc tests first, one class per area: parse, truth table, equivalence, normal form,
    resolution, resolution check and natural deduction check. They cover the errors (400 with code
    and column, 422 for limits), OpenAPI and CORS;
  - then thin controllers over an `Engine` facade that applies the limits, DTO records (the
    engine model is not exposed), and a `@RestControllerAdvice` that returns RFC 9457 problem
    details with a `code` property.
- **Decisions:**
  - `/api/truth-table` takes a formula or an argument; it is an argument when it has ∴ or `:.`;
  - the defaults are `strategy=general`, `simplify=false`, `linear=false` and `mode=full`;
  - `/api/hints` arrives with Phase 3;
  - the limits are in `logic.limits.*`: 2000 characters, 10 atoms, 20 000 resolution steps and
    5 s, with the computation on a virtual thread. CORS origins are in `logic.cors.allowed-origins`.
- **AI mistakes caught by the tests:**
  - `spring.mvc.problemdetails.enabled` registered Spring's own handler, which answered before
    the project's advice, so the response had no `code`;
  - Jackson 3 rejects a missing primitive `boolean`, so optional flags are `Boolean`.

## Phase 3: explanations and hints

- **What Claude did:**
  - tests first. Every hint is checked by the engine:
    - normal-form steps are equivalences (jqwik);
    - every suggested resolution or proof line passes its checker;
    - following resolution hints reaches □ for every valid bank entry, in general and linear
      resolution;
    - following level-3 proof hints proves at least 80 % of the bank's valid proofs;
  - then the `hint` package in `logic-core`:
    - `NormalFormHints`: the next law of the method;
    - `ResolutionHints`: the next line of an engine refutation of what is written;
    - `NaturalDeductionHints` with a `Prover`;
  - and `POST /api/hints` plus `messages.properties` (one explanation per error code, rule and law)
    in `logic-api`.
- **Result:** following only level-3 hints proves **62 of the 64** valid natural deduction
  entries of the bank (97 %; uoc-13e-1 and uoc-13e-2 are not finished).
- **Design:**
  - The prover follows section 2.3 of the module: introduce the goal's main connective, work
    forward with E∧, E→ and E¬, use E→ backwards, prove by cases with E∨, and as a last resort
    reduce to the absurd.
  - While the student's lines are a prefix of the proof the prover finds from the premises, the
    hint is that proof's next line. When the student has taken another path, the plan of each
    open subproof is inferred from its hypothesis and the goal.
  - Hints only use the basic rules, so they are valid in both modes.
- **AI mistakes caught by the tests:**
  - the first prover looped: it iterated a line the scope already had, and it reopened a case of
    the same disjunction inside itself;
  - inferring the plan of each subproof from scratch at every hint was unstable (10g never ended).
    It was solved by following the prover's own proof while the student does;
  - the test for the normal-form hint expected ¬P ∨ Q ∧ R. Under the UOC precedence that reads as
    (¬P ∨ Q) ∧ R; the right answer is ¬P ∨ (Q ∧ R).


## Phase 4: quality and tests

- **What Claude did:**
  - JaCoCo in every module (report at `verify`) and PIT in `logic-core` (profile `mutation`);
    CI uploads the coverage report and runs PIT in its own job, with the score in the job
    summary;
  - a JMH module, `logic-bench`, that times truth tables, CNF and DNF for 4 to 12 atoms;
  - Spring Boot Actuator with `/actuator/health` (and the liveness and readiness probes);
  - a property over the bank: adding correct `it` lines keeps every valid proof valid;
  - the `test-auditor` subagent on all of `logic-core`, and tests for its findings.
- **PIT (local, with bank/uoc):** 1361 mutants, 1002 detected: **74 %** mutation score, 84 %
  test strength, 88 % line coverage of the mutated classes. Below the 80 % orientative target.
  Most survivors are in the hint package (the prover's heuristics), where a mutant often finds
  another valid proof and no test can tell. In CI the score is lower, because bank/uoc is not
  there.
- **Benchmark** (JMH, 1 fork, 1 warm-up and 2 measurement iterations, worst-case formula of
  n atoms, ms per operation):

  | Atoms | Truth table | CNF | DNF |
  | --- | --- | --- | --- |
  | 4 | 0.016 | 0.017 | 0.009 |
  | 6 | 0.137 | 0.062 | 0.011 |
  | 8 | 0.421 | 0.665 | 0.024 |
  | 10 | 1.632 | 4.372 | 0.017 |
  | 12 | 9.893 | 103.8 | 0.022 |

  CNF grows fastest (distribution). At the limit of **10 atoms** every operation is under 5 ms,
  three orders of magnitude below the 5 s timeout, so the limits stay as they are: 10 atoms,
  2000 characters, 20 000 resolution steps and 5 s. The module's exercises use at most 6 atoms.
- **Test audit findings and what was done:**
  - closed with new tests: the exact atom-limit boundary (10 allowed, 11 refused); the linear
    step resolves on the rightmost literal of the trunk (asserted on every step); a linear search
    that exhausts its alternatives is not valid; pure-literal removal is repeated until nothing
    changes; ED 2, 4, 5 and 3 right to left; E∧ on the left conjunct; I∨ with the disjunct on the
    left; too many references; repeated subformulas get one truth-table column. All passed
    without changes to the engine.
  - left open: raise the generator depth of the resolution property (cost); full-mode and
    support-set hint tests; an independent oracle for minimal parentheses.
- **Open questions for Jorge:**
  - two `ProofVerifierTest` cases only assert that there is an error, because the specification
    does not say which code they should give;
  - the specification does not define the verdict of resolution on an empty clause set.
- **How the benchmark was run:** `logic-core` is not installed in `~/.m2`, so
  `logic-bench` was run with an explicit classpath and JDK 21 (the default `java` on the PATH is
  Java 8, which cannot load the generated classes).

## Phase 5: Angular frontend

- **What Claude did:**
  - Angular 21 (the newest that runs on the local Node 22.12; Angular 22 needs Node 22.22),
    standalone components with signals, lazy routes, one service per API area, a common error
    interceptor that turns every failure into a Spanish message, and a small `RequestState`
    for loading, result and error;
  - screens: examples (generated from `bank/public` only, without solutions, by
    `frontend/scripts/examples.py`), formula editor (symbol toolbar, ASCII, live validation with a
    caret under the error column, "ver parentizado"), truth tables (V/F, intermediate columns on
    demand, counterexamples highlighted, inconsistent-premises warning, equivalence), normal forms
    (collapsible steps, before and after highlighted, hints), resolution (inverted tree with □ at
    the bottom, trunk and lateral clauses told apart, revoked decisions, checker and hints) and
    natural deduction (line editor with subproof levels, basic/full mode, per-line verdict, three
    hint levels and "add this line");
  - accessibility: skip link, labelled toolbar and buttons, `aria-live` verdicts, `aria-invalid`,
    a tree role for the resolution tree, visible focus, AA contrast;
  - tests: 20 component tests (Vitest) and a Playwright E2E test of the natural-deduction flow
    against the real API jar and dev server (own ports 8181 and 4300). CI runs Prettier, the
    build, the unit tests and the E2E test.
- **Not verified locally:**
  - the E2E test. On this machine JDK 21 cannot open the Unix-domain socket that Java NIO uses
    for its selector (`Invalid argument: connect`), so no embedded Tomcat starts, inside or
    outside the sandbox. It will run in CI on Linux;
  - Lighthouse. The screens were checked by hand in a browser, on desktop and mobile widths,
    without the API.
- **AI mistakes caught:**
  - with the API down, the dev proxy answers 500 with a text body and the screen said only
    "Error 500"; the interceptor now explains it (test first);
  - the proof table overflowed on a phone; it now scrolls inside its own container.
- **Jorge's tasks:** three usability tests with classmates, in `docs/usability.md`.
- **Note:** `npm ci` needs `--legacy-peer-deps`: npm 10.9 fails on the vitest peer set with
  "Cannot read properties of null (reading 'edgesOut')".

## Phase 6: deployment and presentation

- **What Claude did:**
  - a multi-stage `Dockerfile` for the API (Maven Wrapper on JDK 21, Spring Boot layers on a JRE,
    non-root user, health check on the readiness probe) and one for the frontend (nginx, which
    also proxies `/api`); `compose.yaml` runs both (app on :8000, API on :8081);
  - the frontend reads the API URL at run time from `public/config.js`, so one build works on
    any host; `_redirects` gives Cloudflare Pages the SPA fallback;
  - CI builds both images; `release.yml` runs when a release is published: API image to GHCR,
    the host's deploy hook, and the frontend to Cloudflare Pages. Each deploy step is skipped
    until its secret exists;
  - `docs/hosting.md`: hosting options for the API with approximate costs (to be checked), and the
    secrets and variables to set. Claude recommends Render (least setup) or Cloud Run (faster cold
    starts);
  - the English README, with the "How this was built with Claude Code" section drafted from this
    log.
- **Not verified locally:** the Docker images. The Docker daemon was not running on this
  machine; CI builds them on every push.
- **Jorge's tasks:** choose the host and set the secrets, review and sign the README section,
  record the demo GIF and video, fill in the approximate cost of Claude, and the portfolio page.
