package controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import modele.Habitude;
import modele.SuiviHabitude;
import outil.AppLogger;
import outil.Filters;
import service.HabitudeService;
import service.StatisticsService;
import session.Session;
import ui.Async;

public class HabitController {
  public record DayRow(LocalDate date, Integer trackingId, boolean completed, boolean recorded) {}

  private record TrackingData(List<DayRow> rows, double rate, long streak) {}

  private HabitudeService service;
  private StatisticsService statistics;
  private Habitude selected;
  private final ObservableList<Habitude> loadedItems = FXCollections.observableArrayList();
  private final FilteredList<Habitude> filteredItems = new FilteredList<>(loadedItems);
  @FXML private TextField searchField;
  @FXML private VBox page;
  @FXML private TableView<Habitude> habitTable;
  @FXML private TableColumn<Habitude, String> nameColumn, activeColumn;
  @FXML private TableView<DayRow> trackingTable;
  @FXML private TableColumn<DayRow, LocalDate> dateColumn;
  @FXML private TableColumn<DayRow, Boolean> completedColumn;
  @FXML private TableColumn<DayRow, String> statusColumn;
  @FXML private TextField nameField;
  @FXML private TextArea descriptionField;
  @FXML private DatePicker startDate, endDate;
  @FXML private CheckBox activeOnly;
  @FXML
  private Label nameError,
      errorLabel,
      successLabel,
      formTitle,
      trackingTitle,
      rateLabel,
      streakLabel;
  @FXML private ProgressIndicator loading;
  @FXML private Button saveButton, activeButton;

  @FXML
  private void initialize() {
    service = Session.getInstance().getHabits();
    statistics = Session.getInstance().getStatistics();
    startDate.setValue(LocalDate.now().minusDays(6));
    endDate.setValue(LocalDate.now());
    nameColumn.setCellValueFactory(value -> new ReadOnlyStringWrapper(value.getValue().getName()));
    activeColumn.setCellValueFactory(
        value -> new ReadOnlyStringWrapper(value.getValue().isActive() ? "Active" : "Inactive"));
    dateColumn.setCellValueFactory(value -> new ReadOnlyObjectWrapper<>(value.getValue().date()));
    dateColumn.setCellFactory(
        column ->
            new TableCell<>() {
              @Override
              protected void updateItem(LocalDate value, boolean empty) {
                super.updateItem(value, empty);
                setText(
                    empty || value == null
                        ? null
                        : value.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
              }
            });
    statusColumn.setCellValueFactory(
        value -> new ReadOnlyStringWrapper(value.getValue().recorded() ? "Saisi" : "À renseigner"));
    completedColumn.setCellValueFactory(
        value -> new ReadOnlyObjectWrapper<>(value.getValue().completed()));
    completedColumn.setCellFactory(
        column ->
            new TableCell<>() {
              private final CheckBox check = new CheckBox();

              {
                check.setOnAction(
                    event -> {
                      DayRow row = getTableRow().getItem();
                      if (row != null) saveTracking(row, check.isSelected());
                    });
              }

              @Override
              protected void updateItem(Boolean value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) setGraphic(null);
                else {
                  check.setSelected(value);
                  check.setDisable(selected == null || !selected.isActive());
                  setGraphic(check);
                }
              }
            });
    habitTable
        .getSelectionModel()
        .selectedItemProperty()
        .addListener(
            (observable, oldValue, value) -> {
              selected = value;
              activeButton.setDisable(value == null);
              if (value != null) {
                nameField.setText(value.getName());
                descriptionField.setText(value.getDescription());
                formTitle.setText("Modifier l’habitude");
                saveButton.setText("Enregistrer les modifications");
                activeButton.setText(value.isActive() ? "Désactiver" : "Réactiver");
                loadTracking();
              } else {
                trackingTable.getItems().clear();
                trackingTitle.setText("Suivi quotidien");
                rateLabel.setText("—");
                streakLabel.setText("—");
              }
            });
    SortedList<Habitude> sortedItems = new SortedList<>(filteredItems);
    sortedItems.comparatorProperty().bind(habitTable.comparatorProperty());
    habitTable.setItems(sortedItems);
    searchField.textProperty().addListener((observable, previous, current) -> applyFilters());
    newHabit();
    load();
  }

  private void applyFilters() {
    Integer previousId = selected == null ? null : selected.getId();
    filteredItems.setPredicate(
        entry -> Filters.textMatches(entry.getName(), searchField.getText()));
    if (previousId != null
        && habitTable.getItems().stream().noneMatch(item -> item.getId().equals(previousId)))
      newHabit();
  }

  @FXML
  private void resetFilters() {
    searchField.clear();
  }

  @FXML
  private void load() {
    boolean filter = activeOnly.isSelected();
    Integer keep = selected == null ? null : selected.getId();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> service.list(filter),
        habits -> {
          loadedItems.setAll(habits);
          if (keep != null)
            habits.stream()
                .filter(habit -> habit.getId().equals(keep))
                .findFirst()
                .ifPresent(habit -> habitTable.getSelectionModel().select(habit));
          if (habitTable.getSelectionModel().getSelectedItem() == null) newHabit();
        });
  }

  @FXML
  private void newHabit() {
    habitTable.getSelectionModel().clearSelection();
    selected = null;
    nameField.clear();
    descriptionField.clear();
    formTitle.setText("Nouvelle habitude");
    saveButton.setText("Créer l’habitude");
    activeButton.setDisable(true);
    Async.message(nameError, "");
  }

  @FXML
  private void save() {
    Async.message(successLabel, "");
    String name = nameField.getText(), description = descriptionField.getText();
    Async.message(nameError, name.isBlank() ? "Indiquez un nom." : "");
    if (name.isBlank()) return;
    Integer id = selected == null ? null : selected.getId();
    Async.run(
        page,
        loading,
        errorLabel,
        () ->
            id == null ? service.create(name, description) : service.update(id, name, description),
        habit -> {
          AppLogger.info(
              HabitController.class,
              (id == null ? "Habit created id=" : "Habit updated id=") + habit.getId());
          Async.message(successLabel, "Habitude enregistrée.");
          load();
        });
  }

  @FXML
  private void toggleActive() {
    Async.message(successLabel, "");
    if (selected == null) return;
    int id = selected.getId();
    boolean active = !selected.isActive();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          service.setActive(id, active);
          AppLogger.info(HabitController.class, "Habit activation id=" + id + " active=" + active);
          return true;
        },
        result -> {
          Async.message(
              successLabel,
              active ? "Habitude réactivée." : "Habitude désactivée. Son suivi est conservé.");
          load();
        });
  }

  @FXML
  private void loadTracking() {
    if (selected == null) return;
    LocalDate start = startDate.getValue(), end = endDate.getValue();
    if (start == null || end == null) {
      Async.message(errorLabel, "Choisissez les dates du suivi.");
      return;
    }
    Habitude habit = selected;
    int id = habit.getId();
    trackingTitle.setText("Suivi · " + habit.getName());
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          List<SuiviHabitude> entries = service.listTracking(id, start, end);
          Map<LocalDate, SuiviHabitude> byDate = new HashMap<>();
          for (SuiviHabitude entry : entries) byDate.put(entry.getTrackingDate(), entry);
          List<DayRow> rows = new ArrayList<>();
          for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            SuiviHabitude entry = byDate.get(day);
            rows.add(
                new DayRow(
                    day,
                    entry == null ? null : entry.getId(),
                    entry != null && entry.isCompleted(),
                    entry != null));
          }
          return new TrackingData(
              rows,
              statistics.completionRate(id, start, end),
              statistics.consecutiveStreak(id, LocalDate.now()));
        },
        data -> {
          if (selected == null || !selected.getId().equals(id)) return;
          trackingTable.getItems().setAll(data.rows());
          rateLabel.setText(String.format(Locale.FRANCE, "%.0f %% sur la période", data.rate()));
          streakLabel.setText(data.streak() + " jour(s) jusqu’à aujourd’hui");
        });
  }

  private void saveTracking(DayRow row, boolean completed) {
    if (selected == null) return;
    Async.message(successLabel, "");
    int id = selected.getId();
    Async.run(
        page,
        loading,
        errorLabel,
        () ->
            row.trackingId() == null
                ? service.recordTracking(id, row.date(), completed)
                : service.updateTracking(row.trackingId(), completed),
        entry -> {
          AppLogger.info(HabitController.class, "Habit tracking saved id=" + entry.getId());
          Async.message(successLabel, "Suivi enregistré.");
          loadTracking();
        },
        cause -> trackingTable.refresh());
  }
}
