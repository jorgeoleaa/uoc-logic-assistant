package dev.jorgeolea.logic.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * @param input the argument
 * @param proof one line per row: number, a {@code |} per subproof level, formula, rule and
 *     references
 * @param mode {@code basic} (only the 9 basic rules) or {@code full}; full by default
 */
public record NaturalDeductionRequest(
    @NotBlank String input, @NotBlank String proof, @Pattern(regexp = "basic|full") String mode) {}
