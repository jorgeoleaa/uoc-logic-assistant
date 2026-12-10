package dev.jorgeolea.logic.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * @param equivalent same value in every row
 * @param distinguishing the first interpretation where they differ, e.g. {@code "P=V, Q=F"}
 * @param table the joint table
 * @param leftValues value of the left formula per row
 * @param rightValues value of the right formula per row
 * @param steps the trace
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EquivalenceResponse(
    boolean equivalent,
    String distinguishing,
    TruthTableResponse table,
    List<String> leftValues,
    List<String> rightValues,
    List<StepDto> steps) {}
