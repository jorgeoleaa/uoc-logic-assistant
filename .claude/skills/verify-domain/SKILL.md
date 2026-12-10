---
name: verify-domain
description: Run the exercise bank (bank/public and, if present locally, bank/uoc) against the engine and summarise failures by exercise type and by source exercise. Use after any engine change, before the last commit of a phase, or when Jorge asks whether the engine matches the Solucionario.
---

# /verify-domain

Checks the engine against the reference exercises.

## Steps

1. Report which banks exist: `bank/public/` (always) and `bank/uoc/` (local only, never committed).
   Count entries per `type` and per `logic` (`propositional` / `predicate`).
2. Run the bank tests:

   ```bash
   ./mvnw -pl logic-core -am test -Dtest='Bank*Test' -Dsurefire.failIfNoSpecifiedTests=false
   ```

   (`mvnw.cmd` on Windows.) `BankSchemaTest` validates the format of every entry; the acceptance
   tests added in Phase 1 run each entry through the engine. Entries with `logic: predicate` are
   expected to be skipped until the predicate engine exists.
3. Read `logic-core/target/surefire-reports/*.txt` and `*.xml` and build the summary:

   | Type | Entries | Passed | Failed | Skipped |
   | --- | --- | --- | --- | --- |

   followed by every failure grouped by **source exercise** (the `source` field, e.g.
   "ejercicio 9a"), with the entry id, what was expected and what the engine produced.
4. Classify each failure as one of: *transcription suspect* (entry does not parse or contradicts the
   PDF), *engine bug*, or *possible erratum in the Solucionario*. Do not decide: list the evidence.
5. **Do not edit `bank/`.** End with the list of candidate issues for Jorge to decide.
