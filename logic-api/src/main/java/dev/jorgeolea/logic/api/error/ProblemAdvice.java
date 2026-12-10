package dev.jorgeolea.logic.api.error;

import dev.jorgeolea.logic.api.web.Explanations;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Translates errors into RFC 9457 problem details with a {@code code}, the {@code column} when
 * there is one, and the Spanish {@code explanation} of the code for the student.
 */
@RestControllerAdvice
@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
public class ProblemAdvice {

  private final Explanations explanations;

  public ProblemAdvice(Explanations explanations) {
    this.explanations = explanations;
  }

  @ExceptionHandler(ApiException.class)
  ProblemDetail api(ApiException e) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(e.status(), e.getMessage());
    problem.setTitle(
        e.status() == HttpStatus.BAD_REQUEST ? "Entrada no válida" : "Límite de cálculo superado");
    problem.setProperty("code", e.code());
    e.column().ifPresent(c -> problem.setProperty("column", c));
    String explanation = explanations.error(e.code());
    if (!explanation.isBlank()) {
      problem.setProperty("explanation", explanation);
    }
    return problem;
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ProblemDetail invalid(MethodArgumentNotValidException e) {
    String detail =
        e.getBindingResult().getFieldErrors().stream()
            .map(f -> f.getField() + ": " + f.getDefaultMessage())
            .collect(Collectors.joining("; "));
    return request(detail);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ProblemDetail unreadable(HttpMessageNotReadableException e) {
    return request("El cuerpo de la petición no es un JSON válido para esta operación");
  }

  private static ProblemDetail request(String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    problem.setTitle("Petición no válida");
    problem.setProperty("code", "INVALID_REQUEST");
    return problem;
  }
}
