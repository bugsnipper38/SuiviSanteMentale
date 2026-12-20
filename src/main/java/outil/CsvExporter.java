package outil;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import modele.EntreeHumeur;

/** Writes spreadsheet-friendly CSV files without depending on JavaFX or a database. */
public final class CsvExporter {
  public record HabitRate(String name, double rate) {}

  public record Summary(
      LocalDate start,
      LocalDate end,
      OptionalDouble sevenDays,
      OptionalDouble thirtyDays,
      String trend,
      Optional<EntreeHumeur> best,
      Optional<EntreeHumeur> worst,
      List<HabitRate> rates) {
    public Summary {
      rates = List.copyOf(rates);
    }
  }

  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  private CsvExporter() {}

  public static void exportMoods(List<EntreeHumeur> entries, Path destination) throws IOException {
    List<List<String>> rows = new ArrayList<>();
    rows.add(List.of("Date", "Score", "Commentaire"));
    for (EntreeHumeur entry : entries) {
      rows.add(
          List.of(
              entry.getEntryDate().format(DATE),
              Integer.toString(entry.getScore()),
              Objects.toString(entry.getComment(), "")));
    }
    write(rows, destination);
  }

  public static void exportHabitRates(List<HabitRate> rates, Path destination) throws IOException {
    List<List<String>> rows = new ArrayList<>();
    rows.add(List.of("Habitude", "Taux de réalisation (%)"));
    for (HabitRate rate : rates) rows.add(List.of(rate.name(), number(rate.rate())));
    write(rows, destination);
  }

  public static void exportSummary(Summary summary, Path destination) throws IOException {
    List<List<String>> rows = new ArrayList<>();
    rows.add(List.of("Section", "Indicateur", "Valeur"));
    rows.add(List.of("Période", "Du", summary.start().format(DATE)));
    rows.add(List.of("Période", "Au", summary.end().format(DATE)));
    rows.add(List.of("Humeur", "Moyenne sur 7 jours", average(summary.sevenDays())));
    rows.add(List.of("Humeur", "Moyenne sur 30 jours", average(summary.thirtyDays())));
    rows.add(
        List.of(
            "Humeur",
            "Tendance de la période",
            switch (summary.trend()) {
              case "up" -> "En hausse";
              case "down" -> "En baisse";
              case "empty" -> "Aucune entrée";
              default -> "Stable";
            }));
    rows.add(List.of("Humeur", "Meilleure humeur", day(summary.best())));
    rows.add(List.of("Humeur", "Humeur la plus basse", day(summary.worst())));
    for (HabitRate rate : summary.rates()) {
      rows.add(List.of("Habitude", rate.name(), number(rate.rate()) + " %"));
    }
    write(rows, destination);
  }

  private static String average(OptionalDouble value) {
    return value.isPresent() ? number(value.getAsDouble()) + " / 5" : "Aucune entrée";
  }

  private static String day(Optional<EntreeHumeur> entry) {
    return entry
        .map(value -> value.getEntryDate().format(DATE) + " : " + value.getScore() + " / 5")
        .orElse("Aucune entrée");
  }

  private static String number(double value) {
    return String.format(Locale.FRANCE, "%.1f", value);
  }

  private static void write(List<List<String>> rows, Path destination) throws IOException {
    try (BufferedWriter writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
      writer.write('\uFEFF');
      for (List<String> row : rows) {
        for (int index = 0; index < row.size(); index++) {
          if (index > 0) writer.write(';');
          writer.write(cell(row.get(index)));
        }
        writer.write("\r\n");
      }
    }
  }

  private static String cell(String value) {
    String text = Objects.toString(value, "");
    String significant = text.stripLeading();
    // A quoted formula is still executable in a spreadsheet; prefix it before escaping quotes.
    if ((!text.isEmpty() && "\t\r\n".indexOf(text.charAt(0)) >= 0)
        || (!significant.isEmpty() && "=+-@".indexOf(significant.charAt(0)) >= 0)) {
      text = "'" + text;
    }
    return "\"" + text.replace("\"", "\"\"") + "\"";
  }
}
