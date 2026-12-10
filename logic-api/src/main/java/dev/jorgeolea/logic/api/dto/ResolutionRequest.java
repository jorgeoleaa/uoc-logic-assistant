package dev.jorgeolea.logic.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * @param input an argument
 * @param strategy {@code general}, {@code linear} or {@code support-set}; general by default
 * @param simplify apply pure literal and subsumption first
 */
public record ResolutionRequest(
    @NotBlank String input,
    @Pattern(regexp = "general|linear|support-set") String strategy,
    Boolean simplify) {

  public boolean simplifyOrDefault() {
    return Boolean.TRUE.equals(simplify);
  }
}
