package dev.jorgeolea.logic.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * @param level the level given
 * @param text the hint up to that level, in Spanish
 * @param line the next line to write (level 3 only, when there is one)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HintResponse(int level, String text, String line) {}
