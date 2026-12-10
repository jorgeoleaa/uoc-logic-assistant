package dev.jorgeolea.logic.api.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * A formula or an argument, in Unicode or ASCII.
 *
 * @param input e.g. {@code "P -> Q, P :. Q"}
 */
public record TextRequest(@NotBlank String input) {}
