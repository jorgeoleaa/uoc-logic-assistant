# ADR 0001: Pure Java engine without Spring

- Status: Proposed
- Date: 2026-12-10
- Deciders: Jorge

## Context

The product has an engine (parsing, truth tables, normal forms, resolution, natural deduction), a
REST API and an Angular frontend. The engine is about 70 % of the work and carries all the domain
risk. It must be tested exhaustively (thousands of property-based cases, mutation testing) and may be
reused later by other front ends, such as a CLI or a future AI tutor.

## Decision

The engine lives in its own Maven module, `logic-core`, written in plain Java 21 with **no runtime
dependencies**: no Spring, no Jackson, no logging framework. Test-scope dependencies are allowed
(JUnit 5, AssertJ, jqwik, and a YAML reader for the exercise bank).

`logic-api` depends on `logic-core` and only translates HTTP into engine calls: DTOs, mappers,
error translation and limits. It holds no domain logic.

## Consequences

- The engine is tested in isolation, fast, without a Spring context.
- Domain types never leak framework annotations; the API has its own DTOs.
- Anything the engine needs from outside (such as the atom limit) is passed in as plain parameters
  or configuration records, not injected.
- The `domain-reviewer` checks that no Spring import appears in `logic-core` and that controllers
  contain no domain logic.
