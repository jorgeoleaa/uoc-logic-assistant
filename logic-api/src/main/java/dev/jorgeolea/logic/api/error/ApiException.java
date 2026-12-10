package dev.jorgeolea.logic.api.error;

import java.util.Optional;
import org.springframework.http.HttpStatus;

/** An error to return as a problem detail. */
public class ApiException extends RuntimeException {

  private final HttpStatus status;
  private final String code;
  private final Integer column;

  public ApiException(HttpStatus status, String code, String message, Integer column) {
    super(message, null, false, false);
    this.status = status;
    this.code = code;
    this.column = column;
  }

  public HttpStatus status() {
    return status;
  }

  public String code() {
    return code;
  }

  public Optional<Integer> column() {
    return Optional.ofNullable(column);
  }
}
