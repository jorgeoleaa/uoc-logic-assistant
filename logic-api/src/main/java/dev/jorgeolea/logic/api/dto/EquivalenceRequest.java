package dev.jorgeolea.logic.api.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * @param left a formula
 * @param right another formula
 */
public record EquivalenceRequest(@NotBlank String left, @NotBlank String right) {}
