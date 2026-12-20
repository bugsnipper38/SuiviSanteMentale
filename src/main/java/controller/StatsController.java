package controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import modele.EntreeHumeur;
import modele.Habitude;
import outil.AppLogger;
import outil.CsvExporter;
import outil.CsvExporter.HabitRate;
import service.HabitudeService;
import service.HumeurService;
import service.StatisticsService;
import session.Session;
import ui.Async;

public final class StatsController {
  private CsvExporter.Summary displayedSummary;

  private record StatisticsData(
      OptionalDouble sevenDays,
      OptionalDouble thirtyDays,
      String trend,
      Optional<EntreeHumeur> best,
      Optional<EntreeHumeur> worst,
      List<EntreeHumeur> entries,
      List<HabitRate> rates) {}

  private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final Locale FRENCH = Locale.FRANCE;
  @FXML private VBox page;
  @FXML private DatePicker startDate;
  @FXML private DatePicker endDate;
  @FXML private Label averageSeven;
  @FXML private Label averageThirty;
  @FXML private Label trendLabel;
  @FXML private Label bestDay;
  @FXML private Label worstDay;
  @FXML private Label errorLabel;
  @FXML private Label successLabel;
  @FXML private Button exportButton;
  @FXML private ProgressIndicator loading;
  @FXML private LineChart<String, Number> moodChart;
  @FXML private VBox chartEmpty;
  @FXML private TableView<HabitRate> habitTable;
  @FXML private TableColumn<HabitRate, String> habitColumn;
  @FXML private TableColumn<HabitRate, String> rateColumn;

  @FXML
  private void initialize() {
    startDate.setValue(LocalDate.now().minusDays(29));
    endDate.setValue(LocalDate.now());
    habitColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().name()));
    rateColumn.setCellValueFactory(
        cell ->
            new ReadOnlyStringWrapper(String.format(FRENCH, "%.0f %%", cell.getValue().rate())));
    load();
  }

  @FXML
  private void load() {
    LocalDate start = startDate.getValue();
    LocalDate end = endDate.getValue();
    if (start == null || end == null) {
      Async.message(errorLabel, "Choisissez les deux dates de la période.");
      return;
    }
    StatisticsService statistics = Session.getInstance().getStatistics();
    HumeurService moods = Session.getInstance().getMoods();
    HabitudeService habits = Session.getInstance().getHabits();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          OptionalDouble seven = statistics.averageOverSevenDays();
          OptionalDouble thirty = statistics.averageOverThirtyDays();
          String trend = statistics.moodTrend(start, end);
          Optional<EntreeHumeur> best = statistics.bestMoodDay(start, end);
          Optional<EntreeHumeur> worst = statistics.worstMoodDay(start, end);
          List<EntreeHumeur> entries = moods.list(start, end);
          List<HabitRate> rates = new ArrayList<>();
          for (Habitude habit : habits.list(false)) {
            rates.add(
                new HabitRate(
                    habit.getName(), statistics.completionRate(habit.getId(), start, end)));
          }
          return new StatisticsData(seven, thirty, trend, best, worst, entries, rates);
        },
        data -> {
          averageSeven.setText(formatAverage(data.sevenDays()));
          averageThirty.setText(formatAverage(data.thirtyDays()));
          trendLabel.setText(
              data.entries().isEmpty()
                  ? "—"
                  : switch (data.trend()) {
                    case "up" -> "En hausse";
                    case "down" -> "En baisse";
                    default -> "Stable";
                  });
          bestDay.setText(formatDay(data.best()));
          worstDay.setText(formatDay(data.worst()));
          XYChart.Series<String, Number> series = new XYChart.Series<>();
          data.entries().stream()
              .sorted(java.util.Comparator.comparing(EntreeHumeur::getEntryDate))
              .forEach(
                  entry ->
                      series
                          .getData()
                          .add(
                              new XYChart.Data<>(
                                  entry.getEntryDate().format(DATE), entry.getScore())));
          moodChart.getData().clear();
          moodChart.getData().add(series);
          Async.visible(moodChart, !data.entries().isEmpty());
          Async.visible(chartEmpty, data.entries().isEmpty());
          habitTable.getItems().setAll(data.rates());
          displayedSummary =
              new CsvExporter.Summary(
                  start,
                  end,
                  data.sevenDays(),
                  data.thirtyDays(),
                  data.entries().isEmpty() ? "empty" : data.trend(),
                  data.best(),
                  data.worst(),
                  data.rates());
          exportButton.setDisable(false);
        });
  }

  private String formatAverage(OptionalDouble value) {
    return value.isPresent() ? String.format(FRENCH, "%.1f / 5", value.getAsDouble()) : "—";
  }

  private String formatDay(Optional<EntreeHumeur> value) {
    return value
        .map(entry -> entry.getEntryDate().format(DATE) + " · " + entry.getScore() + " / 5")
        .orElse("Aucune entrée sur cette période.");
  }

  @FXML
  private void exportCsv() {
    if (displayedSummary == null) return;
    FileChooser chooser = new FileChooser();
    chooser.setTitle("Exporter les statistiques");
    chooser.setInitialFileName("statistiques-" + LocalDate.now() + ".csv");
    chooser
        .getExtensionFilters()
        .add(new FileChooser.ExtensionFilter("Fichier CSV (*.csv)", "*.csv"));
    java.io.File file = chooser.showSaveDialog(page.getScene().getWindow());
    if (file == null) return;
    exportTo(file.toPath());
  }

  private void exportTo(java.nio.file.Path target) {
    if (displayedSummary == null) return;
    CsvExporter.Summary snapshot = displayedSummary;
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          CsvExporter.exportSummary(snapshot, target);
          AppLogger.info(
              StatsController.class, "CSV export completed file=" + target.getFileName());
          return target.getFileName().toString();
        },
        name -> Async.message(successLabel, "Export enregistré : " + name));
  }

  @FXML
  private void openMood() {
    MainController.openMood();
  }
}
