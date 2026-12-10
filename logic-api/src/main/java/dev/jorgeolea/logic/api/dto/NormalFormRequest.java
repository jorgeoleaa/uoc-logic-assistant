package dev.jorgeolea.logic.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * @param input a formula
 * @param form CNF or DNF
 */
public record NormalFormRequest(@NotBlank String input, @NotNull Type form) {

  /** The normal form asked for. */
  public enum Type {
    CNF,
    DNF
  }
}
