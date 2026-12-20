package outil;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import modele.EntreeHumeur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CsvExporterTest {
  @TempDir Path directory;

  @Test
  void writesUtf8BomFrenchHeadersAndEscapedContent() throws IOException {
    Path output = directory.resolve("moods.csv");
    CsvExporter.exportMoods(List.of(entry("Été ; \"calme\"\nLecture")), output);
    byte[] bytes = Files.readAllBytes(output);
    assertArrayEquals(
        new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}, java.util.Arrays.copyOf(bytes, 3));
    assertEquals(
        "\uFEFF\"Date\";\"Score\";\"Commentaire\"\r\n"
            + "\"19/12/2026\";\"3\";\"Été ; \"\"calme\"\"\nLecture\"\r\n",
        Files.readString(output, StandardCharsets.UTF_8));
  }

  @ParameterizedTest
  @ValueSource(strings = {"=1+1", "+1+1", "-1+1", "@SUM(A1)", "\tformula", "  =1+1", "\r=1+1"})
  void protectsSpreadsheetFormulas(String value) throws IOException {
    Path output = directory.resolve("formula.csv");
    CsvExporter.exportMoods(List.of(entry(value)), output);
    assertTrue(Files.readString(output).contains("\"'" + value + "\""));
  }

  @Test
  void writesAnEmptyCommentWithoutTheWordNull() throws IOException {
    Path output = directory.resolve("empty.csv");
    CsvExporter.exportMoods(List.of(entry(null)), output);
    assertTrue(Files.readString(output).endsWith(";\"\"\r\n"));
  }

  @Test
  void writesHeadersForAnEmptyExport() throws IOException {
    Path output = directory.resolve("empty.csv");
    CsvExporter.exportMoods(List.of(), output);
    assertEquals(1, Files.readAllLines(output).size());
  }

  @Test
  void exportsFrenchDecimalsAndProtectsHabitNames() throws IOException {
    Path output = directory.resolve("habits.csv");
    CsvExporter.exportHabitRates(List.of(new CsvExporter.HabitRate("=1+1", 54.25)), output);
    assertTrue(Files.readString(output).contains("\"'=1+1\";\"54,3\""));
  }

  @Test
  void exportsEverySummaryMetricAndHabitRate() throws IOException {
    Path output = directory.resolve("summary.csv");
    var summary =
        new CsvExporter.Summary(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 19),
            OptionalDouble.of(3.5),
            OptionalDouble.of(4),
            "up",
            Optional.of(entry("Best")),
            Optional.empty(),
            List.of(new CsvExporter.HabitRate("Lecture", 75)));
    CsvExporter.exportSummary(summary, output);
    String content = Files.readString(output);
    for (String expected :
        List.of(
            "01/12/2026",
            "19/12/2026",
            "3,5 / 5",
            "4,0 / 5",
            "En hausse",
            "Meilleure humeur",
            "Humeur la plus basse",
            "Lecture",
            "75,0 %",
            "Aucune entrée")) {
      assertTrue(content.contains(expected), expected);
    }
  }

  @Test
  void propagatesFileWriteFailures() {
    assertThrows(
        IOException.class,
        () -> CsvExporter.exportMoods(List.of(), directory.resolve("missing/output.csv")));
  }

  private EntreeHumeur entry(String comment) {
    return new EntreeHumeur(1, LocalDate.of(2026, 12, 19), 3, comment, 1);
  }
}
