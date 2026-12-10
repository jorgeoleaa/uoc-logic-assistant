package dev.jorgeolea.logic.bank;

import java.nio.file.Path;

/** A bank file cannot be read as an entry. The message always names the file. */
public final class BankFormatException extends RuntimeException {

  BankFormatException(Path file, String problem) {
    super(file + ": " + problem);
  }

  BankFormatException(Path file, String problem, Throwable cause) {
    super(file + ": " + problem, cause);
  }
}
