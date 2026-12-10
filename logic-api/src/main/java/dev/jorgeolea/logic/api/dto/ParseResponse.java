package dev.jorgeolea.logic.api.dto;

import java.util.List;

/**
 * @param kind {@code formula} or {@code argument}
 * @param canonical with the minimum parentheses
 * @param parenthesized with every binary subformula in parentheses
 * @param atoms in order of first appearance
 * @param steps how the priorities grouped it
 */
public record ParseResponse(
    String kind, String canonical, String parenthesized, List<String> atoms, List<StepDto> steps) {}
