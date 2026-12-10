package dev.jorgeolea.logic.api.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * @param input the argument, whose clause set S the lines marked S must come from
 * @param text the written resolution, one {@code número cláusula S|R i, j|↓ i} per line
 * @param linear check the rules of linear resolution
 */
public record ResolutionCheckRequest(
    @NotBlank String input, @NotBlank String text, Boolean linear) {

  public boolean linearOrDefault() {
    return Boolean.TRUE.equals(linear);
  }
}
