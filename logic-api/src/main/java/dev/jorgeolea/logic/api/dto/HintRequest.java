package dev.jorgeolea.logic.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * @param type {@code normal-form}, {@code resolution} or {@code natural-deduction}
 * @param input the formula (normal form) or the argument
 * @param state what the student has written so far (resolution, natural deduction)
 * @param level 1) approach, 2) rule or law, 3) lines or subformulas
 * @param form CNF or DNF, for normal forms
 * @param strategy for resolution: general, linear or support-set
 * @param mode for natural deduction: basic or full
 */
public record HintRequest(
    @NotNull @Pattern(regexp = "normal-form|resolution|natural-deduction") String type,
    @NotBlank String input,
    String state,
    @NotNull @Min(1) @Max(3) Integer level,
    NormalFormRequest.Type form,
    @Pattern(regexp = "general|linear|support-set") String strategy,
    @Pattern(regexp = "basic|full") String mode) {}
