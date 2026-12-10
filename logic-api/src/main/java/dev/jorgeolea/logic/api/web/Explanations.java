package dev.jorgeolea.logic.api.web;

import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** Spanish explanations of error codes, rules and laws, from messages.properties. */
@Component
public class Explanations {

  private static final Locale SPANISH = Locale.forLanguageTag("es");

  private final MessageSource messages;

  public Explanations(MessageSource messages) {
    this.messages = messages;
  }

  public String error(String code) {
    return messages.getMessage("error." + code, null, "", SPANISH);
  }
}
