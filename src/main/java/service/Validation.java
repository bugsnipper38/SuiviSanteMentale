package service;

import dao.*;
import exception.*;
import java.time.*;
import java.util.*;
import modele.*;

final class Validation {

  private Validation() {}

  static void require(boolean condition, String message) {
    if (!condition) throw new ValidationException(message);
  }

  static String text(String value, int maximum, String field) {

    require(value != null && !value.isBlank(), field + " is required.");
    String trimmed = value.strip();
    require(trimmed.length() <= maximum, field + " exceeds " + maximum + " characters.");
    return trimmed;
  }

  static void date(LocalDate date, Clock clock) {

    require(date != null, "A date is required.");
    require(!date.isAfter(LocalDate.now(clock)), "The date cannot be in the future.");
  }

  static void period(LocalDate start, LocalDate end, Clock clock) {
    date(start, clock);
    date(end, clock);

    require(!start.isAfter(end), "The start date must be on or before the end date.");
  }

  static RuntimeException translateDuplicate(DataAccessException error, String message) {

    Throwable cause = error.getCause();
    while (cause != null) {
      if (cause instanceof java.sql.SQLException sql
          && (sql.getErrorCode() == 1062 || "23505".equals(sql.getSQLState())))
        return new DuplicateException(message, error);
      cause = cause.getCause();
    }
    return error;
  }
}
