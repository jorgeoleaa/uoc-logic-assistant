package dev.jorgeolea.logic.api.dto;

import java.util.List;

/**
 * @param form CNF or DNF
 * @param result the normal form
 * @param clauses its clauses (CNF) or conjunctions of literals (DNF)
 * @param steps phases and laws applied
 */
public record NormalFormResponse(
    String form, String result, List<String> clauses, List<StepDto> steps) {}
