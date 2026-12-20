package controller;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import modele.Rappel;
import outil.AppLogger;
import outil.Filters;
import service.RappelService;
import session.Session;
import ui.Async;
import ui.Dialogs;

public class ReminderController {
  private RappelService service;
  private Rappel selected;
  private final ObservableList<Rappel> loadedItems = FXCollections.observableArrayList();
  private final FilteredList<Rappel> filteredItems = new FilteredList<>(loadedItems);
  @FXML private TextField searchField;
  @FXML private VBox page;
  @FXML private TableView<Rappel> table;
  @FXML private TableColumn<Rappel, String> titleColumn, timeColumn, activeColumn;
  @FXML private TextField titleField, timeField;
  @FXML private CheckBox activeOnly;
  @FXML private Label titleError, timeError, errorLabel, successLabel, formTitle;
  @FXML private Button saveButton, activeButton, deleteButton;
  @FXML private ProgressIndicator loading;

  @FXML
  private void initialize() {
    service = Session.getInstance().getReminders();
    titleColumn.setCellValueFactory(
        value -> new ReadOnlyStringWrapper(value.getValue().getTitle()));
    timeColumn.setCellValueFactory(
        value ->
            new ReadOnlyStringWrapper(
                value.getValue().getTime().format(DateTimeFormatter.ofPattern("HH:mm:ss"))));
    activeColumn.setCellValueFactory(
        value -> new ReadOnlyStringWrapper(value.getValue().isActive() ? "Actif" : "Inactif"));
    table
        .getSelectionModel()
        .selectedItemProperty()
        .addListener(
            (observable, oldValue, value) -> {
              selected = value;
              deleteButton.setDisable(value == null);
              activeButton.setDisable(value == null);
              if (value != null) {
                titleField.setText(value.getTitle());
                timeField.setText(value.getTime().toString());
                formTitle.setText("Modifier le rappel");
                saveButton.setText("Enregistrer les modifications");
                activeButton.setText(value.isActive() ? "Désactiver" : "Réactiver");
              }
            });
    SortedList<Rappel> sortedItems = new SortedList<>(filteredItems);
    sortedItems.comparatorProperty().bind(table.comparatorProperty());
    table.setItems(sortedItems);
    searchField.textProperty().addListener((observable, previous, current) -> applyFilters());
    newReminder();
    load();
  }

  private void applyFilters() {
    Integer previousId = selected == null ? null : selected.getId();
    filteredItems.setPredicate(
        entry -> Filters.textMatches(entry.getTitle(), searchField.getText()));
    if (previousId != null
        && table.getItems().stream().noneMatch(item -> item.getId().equals(previousId)))
      newReminder();
  }

  @FXML
  private void resetFilters() {
    searchField.clear();
  }

  @FXML
  private void load() {
    boolean filter = activeOnly.isSelected();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> service.list(filter),
        reminders -> {
          loadedItems.setAll(reminders);
          newReminder();
        });
  }

  @FXML
  private void newReminder() {
    table.getSelectionModel().clearSelection();
    selected = null;
    titleField.clear();
    timeField.setText("20:30");
    formTitle.setText("Nouveau rappel");
    saveButton.setText("Enregistrer");
    deleteButton.setDisable(true);
    activeButton.setDisable(true);
    Async.message(titleError, "");
    Async.message(timeError, "");
  }

  @FXML
  private void save() {
    Async.message(successLabel, "");
    String title = titleField.getText(), text = timeField.getText();
    Async.message(titleError, title.isBlank() ? "Indiquez un titre." : "");
    Async.message(timeError, text.isBlank() ? "Indiquez une heure." : "");
    if (title.isBlank() || text.isBlank()) return;
    LocalTime time;
    try {
      time = LocalTime.parse(text.strip());
    } catch (DateTimeParseException cause) {
      Async.message(timeError, "Utilisez le format 20:30 ou 20:30:00.");
      return;
    }
    Integer id = selected == null ? null : selected.getId();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> id == null ? service.create(title, time) : service.update(id, title, time),
        reminder -> {
          AppLogger.info(
              ReminderController.class,
              (id == null ? "Reminder created id=" : "Reminder updated id=") + reminder.getId());
          Async.message(successLabel, "Rappel enregistré.");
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
          AppLogger.info(
              ReminderController.class, "Reminder activation id=" + id + " active=" + active);
          return true;
        },
        result -> {
          Async.message(successLabel, active ? "Rappel réactivé." : "Rappel désactivé.");
          load();
        });
  }

  @FXML
  private void delete() {
    Async.message(successLabel, "");
    if (selected == null) return;
    int id = selected.getId();
    if (!Dialogs.confirm(
        "Supprimer le rappel",
        "Le rappel « " + selected.getTitle() + " » sera supprimé.",
        "Supprimer")) return;
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          service.delete(id);
          AppLogger.info(ReminderController.class, "Reminder deleted id=" + id);
          return true;
        },
        result -> {
          Async.message(successLabel, "Rappel supprimé.");
          load();
        });
  }
}
