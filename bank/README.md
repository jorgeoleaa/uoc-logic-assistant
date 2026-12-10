# Exercise bank

Reference exercises the engine is measured against. One YAML file per exercise item, named after
its `id`.

| Folder | Content | In Git | Run by |
| --- | --- | --- | --- |
| `public/` | Original exercises written for this project | Yes | CI and `/verify-domain` |
| `uoc/propositional/` | Transcribed from PID_00265957 (*Lógica de enunciados*) | **Never** | `/verify-domain` (local) |
| `uoc/predicate/` | Transcribed from PID_00265958 (*Lógica de predicados*), out of MVP scope | **Never** | Format check only |

**Rule:** expected values are never edited to make a test pass. A disagreement between the engine
and an entry becomes an issue for Jorge (transcription error, engine bug or erratum).

## Notation

Formulas use the parser notation of `docs/PLAN.md` in Unicode: `¬ ∧ ∨ →`, `∴` before the conclusion,
premises separated by commas, `■` and `□` for the constants. Atoms are single uppercase letters.
Square brackets and braces that the module uses as grouping symbols are transcribed as
parentheses, because the parser only knows `(` `)`. For predicate logic (provisional, see the open
questions below) formulas keep the module's notation, brackets included: `∀x`, `∃x`, `P(x,y)`,
`[ ]`, `{ }`, constants `a, b, c`, functions `f(x)`.

## Ids

| Pattern | Meaning |
| --- | --- |
| `uoc-09a`, `uoc-21d` | Exercise and item of PID_00265957 |
| `uoc-06d-alt`, `uoc-09l-alt` | Alternative answer the solucionario gives ("o también") |
| `uoc-13a-1`, `uoc-13a-2` | The two directions of an equivalence proved by natural deduction |
| `uoc-15a-table1`, `uoc-21a-cnf2` | A sub-result of an exercise (one truth table, one CNF) |
| `uoc-p27-iand-wrong` | Worked example from the body of the module, by page |
| `uoc-pred-…` | Same scheme for PID_00265958 |
| `pub-<type>-NN` | Original exercise |

## Common fields

| Field | Required | Meaning |
| --- | --- | --- |
| `id` | yes | Unique id, equal to the file name without `.yaml`. `uoc-…` or `pub-…` |
| `logic` | yes | `propositional` or `predicate` |
| `source` | yes | Origin. UOC: document, exercise and item, page of the statement and of the solution. Public: `original` |
| `type` | yes | One of the types below |
| `input` | depends | The formula, the argument (`A1, …, An ∴ B`) or the clause set |
| `expected` | yes | Expected result; keys depend on the type |
| `solution` | depends | Worked solution as text (natural deduction, resolution, normal forms) |
| `review` | no | Transcription doubt for Jorge to check against the PDF. Present = not yet confirmed |
| `notes` | no | Free comments (e.g. the solucionario's explanation) |

## Types (propositional)

| Type | Extra fields | `expected` keys |
| --- | --- | --- |
| `parse` | | `wellFormed` (bool, required); `canonical`, `parenthesized` (strings, only if well formed) |
| `truth-table` | | `atoms` (list, order of first appearance), `values` (list of `V`/`F`, one per row in UOC order), `classification` (`tautology` / `antinomy` / `contingent`, optional) |
| `validity` | | `valid` (bool, required), `counterexamples` (list of maps atom → `V`/`F`), `inconsistentPremises` (bool) |

`counterexamples` in `public/` lists every counterexample, in row order. In `uoc/` it holds the ones
the solucionario gives, which can be only some of them: the engine must find at least those.
| `equivalence` | `left`, `right` instead of `input` | `equivalent` (bool, required); optional `atoms`, `leftValues`, `rightValues` |
| `normal-form` | `form`: `CNF` / `DNF` | `result` (string, required) |
| `resolution` | `strategy` (`general` / `linear` / `support-set`, optional); `clauses` and `supportSet` (lists) instead of `input` when the exercise starts from clauses | `valid` (bool, required), `inconsistentPremises` (bool) |
| `natural-deduction` | `mode`: `basic` / `full` (required); `solution` required | `valid` (bool, required: is the *given proof* correct?), `errors` (list of `{line, code, reason}`) |

Rows of a truth table follow the module: first row all `V`, `V` before `F`, the first atom changes
slowest.

### Proof format (`solution` of `natural-deduction`)

As in `docs/PLAN.md`: number, `|` once per subproof level, formula, comment. A new `H` at the same
level starts a new subproof.

```
1  P → Q        P
2  ¬Q           P
3  | P          H
4  | Q          E→ 3, 1
5  | ¬Q         it 2
6  ¬P           I¬ 3, 4, 5
```

### Resolution format (`solution` of `resolution`) — provisional

`docs/PLAN.md` does not define a text format for a resolution yet. Entries use numbered clauses with
their origin: `S` for a clause of the initial set, `R i, j` for a resolvent of lines `i` and `j`.
`□` is the empty clause. All clauses of the set are listed first as `S`, even those the tree does
not use; the support set is given by the `supportSet` field. When the solucionario writes a resolvent
with a repeated literal and then simplifies it, the simplification is its own line, `↓ i`.

```
1  ¬P ∨ Q     S
2  P          S
3  ¬Q         S
4  Q          R 1, 2
5  □          R 3, 4
```

### Error codes (`expected.errors[].code`)

Fixed in sub-phase 1.0 (ADR 0004, enum `ErrorCode`). Every code the bank uses must exist there, and a
test checks it. The natural-deduction codes:
`RULE_NOT_APPLICABLE`, `NOT_FREE`, `INACCESSIBLE_REFERENCE`, `WRONG_REFERENCES`,
`BAD_SUBPROOF_CLOSE`, `RULE_NOT_ALLOWED`, `CONCLUSION_NOT_REACHED`.

## Types (predicate logic) — provisional

Only the common fields are validated; `expected` is free-form and mirrors what the solucionario
states. Types used: `parse`, `variable-scope`, `natural-deduction`, `interpretation`,
`skolem-normal-form`, `resolution`.

## Open questions for Jorge

1. Is the per-type `expected` schema above what you want? (It is the contract for Phase 1 tests.)
2. Resolution text format: is the `S` / `R i, j` format acceptable, or do you want another?
3. ~~Error code names~~: decided in sub-phase 1.0 (ADR 0004).
4. Predicate logic: syntax (variables, constants, functions, brackets) and the types are not in
   `docs/PLAN.md`. The entries are stored for later; nothing in the engine should use them yet.
5. Formalisation exercises: only the solucionario's formula is stored (type `parse`), as the plan
   says. When the solucionario gives two alternatives ("o también"), both are kept as separate
   entries (`…-alt`).
6. Repeated literals: some solucionario trees write `¬P ∨ ¬P` and simplify with `↓` (kept as a
   `↓ i` line), others write the simplified clause directly. Which one should the engine produce?
7. Linear resolution with backtracking (*replanteamiento de la última decisión*): only the final
   tree is stored. What format should the full search (decisions and alternatives) have?
