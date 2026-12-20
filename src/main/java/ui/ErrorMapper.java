package ui;

import exception.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public final class ErrorMapper {
  private static final Map<String, String> MESSAGES =
      Map.ofEntries(
          Map.entry("Incorrect email address or password.", "Courriel ou mot de passe incorrect."),
          Map.entry("The email address is invalid.", "Le courriel n’est pas valide."),
          Map.entry("This email address is already in use.", "Ce courriel est déjà utilisé."),
          Map.entry(
              "The password must contain at least 8 characters.",
              "Le mot de passe doit contenir au moins 8 caractères."),
          Map.entry(
              "The password must not exceed 72 UTF-8 bytes.",
              "Le mot de passe est trop long (72 octets maximum)."),
          Map.entry("The current password is incorrect.", "Le mot de passe actuel est incorrect."),
          Map.entry(
              "A mood entry already exists for this date.",
              "Date déjà utilisée : modifiez l’entrée existante."),
          Map.entry(
              "This habit already has a tracking entry for this date.",
              "Un suivi existe déjà pour cette date. Actualisez la liste."),
          Map.entry("The mood score must be between 1 and 5.", "Choisissez un score entre 1 et 5."),
          Map.entry("A date is required.", "Choisissez une date."),
          Map.entry("The date cannot be in the future.", "La date ne peut pas être future."),
          Map.entry(
              "The start date must be on or before the end date.",
              "La date de début doit précéder la date de fin."),
          Map.entry(
              "This habit is inactive.", "Réactivez cette habitude avant de modifier son suivi."),
          Map.entry("A reminder time is required.", "Indiquez une heure."),
          Map.entry(
              "The time must use whole seconds, without fractional seconds.",
              "L’heure ne doit pas contenir de fraction de seconde."),
          Map.entry(
              "Resource not found for this user.",
              "Cette donnée n’est pas accessible avec votre compte."));

  private ErrorMapper() {}

  public static String toFrench(Throwable error) {
    if (error instanceof DataAccessException)
      return "Accès aux données impossible. Vérifiez MySQL puis actualisez avant de recommencer.";
    String raw = error.getMessage() == null ? "" : error.getMessage();
    if (MESSAGES.containsKey(raw)) return MESSAGES.get(raw);
    if (error instanceof DataNotFoundException)
      return "Cette donnée n’existe plus. Actualisez la liste.";
    if (error instanceof DuplicateException) return "Cette donnée existe déjà.";
    if (error instanceof ValidationException) {
      String translated =
          raw.replace("Habit name", "Le nom de l’habitude")
              .replace("Name", "Le nom")
              .replace("Email", "Le courriel")
              .replace("Title", "Le titre")
              .replace("Message", "Le message")
              .replace(" is required.", " est obligatoire.")
              .replace(" exceeds ", " dépasse ")
              .replace(" characters.", " caractères.");
      if (!translated.equals(raw)) return translated;
      return "Les valeurs saisies ne permettent pas cette opération.";
    }
    return "L’opération n’a pas abouti. Actualisez les données puis réessayez.";
  }

  public static String alertText(String text) {
    String low = "Low mood for 3 consecutive days: episode from ",
        absence = "No mood entry for at least 2 days. Last entry: ";
    if (text == null) return "";
    if (text.startsWith(low)) {
      String[] dates = text.substring(low.length()).split(" to ");
      if (dates.length == 2 && dates[1].length() >= 10)
        return "Humeur basse pendant 3 jours consécutifs, du "
            + date(dates[0])
            + " au "
            + date(dates[1].substring(0, 10))
            + ".";
    }
    if (text.startsWith(absence) && text.length() >= absence.length() + 10)
      return "Aucune saisie depuis au moins 2 jours. Dernière entrée : "
          + date(text.substring(absence.length(), absence.length() + 10))
          + ".";
    return text;
  }

  private static String date(String value) {
    try {
      return LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    } catch (RuntimeException error) {
      return value;
    }
  }
}
