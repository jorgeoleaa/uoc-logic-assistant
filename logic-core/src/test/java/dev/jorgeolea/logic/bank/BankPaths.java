package dev.jorgeolea.logic.bank;

import java.nio.file.Files;
import java.nio.file.Path;

/** Locates {@code bank/} from the {@code bank.root} system property or the working directory. */
public final class BankPaths {

  private BankPaths() {}

  public static Path root() {
    String configured = System.getProperty("bank.root");
    if (configured != null && !configured.isBlank()) {
      return Path.of(configured).toAbsolutePath().normalize();
    }
    for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
      Path candidate = dir.resolve("bank");
      if (Files.isRegularFile(candidate.resolve("README.md"))) {
        return candidate;
      }
    }
    throw new IllegalStateException("bank/ not found: set the bank.root system property");
  }

  public static Path publicBank() {
    return root().resolve("public");
  }

  /** Local only: never committed. */
  public static Path uocBank() {
    return root().resolve("uoc");
  }
}
