package controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import modele.EntreeHumeur;
import outil.AppLogger;
import outil.CsvExporter;
import outil.Filters;
import service.HumeurService;
import session.Session;
import ui.Async;
import ui.Dialogs;

public class MoodController {
  private final DateTimeFormatter dates = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private HumeurService service;
  private EntreeHumeur selected;
  private final ObservableList<EntreeHumeur> loadedItems = FXCollections.observableArrayList();
  private final FilteredList<EntreeHumeur> filteredItems = new FilteredList<>(loadedItems);
  @FXML private TextField searchField;
  @FXML private VBox page;
  @FXML private TableView<EntreeHumeur> table;
  @FXML private TableColumn<EntreeHumeur, LocalDate> dateColumn;
  @FXML private TableColumn<EntreeHumeur, Integer> scoreColumn;
  @FXML private TableColumn<EntreeHumeur, String> commentColumn;
  @FXML private DatePicker startDate, endDate, entryDate;
  @FXML private ComboBox<Integer> scoreBox;
  @FXML private ComboBox<String> scoreFilter;
  @FXML private TextArea commentField;
  @FXML private Label errorLabel, dateError, scoreError, successLabel, formTitle;
  @FXML private ProgressIndicator loading;
  @FXML private Button saveButton, deleteButton;

  @FXML
  private void initialize() {
    service = Session.getInstance().getMoods();
    LocalDate today = LocalDate.now();
    startDate.setValue(today.minusDays(29));
    endDate.setValue(today);
    scoreBox.getItems().setAll(1, 2, 3, 4, 5);
    dateColumn.setCellValueFactory(
        value -> new ReadOnlyObjectWrapper<>(value.getValue().getEntryDate()));
    dateColumn.setCellFactory(
        column ->
            new TableCell<>() {
              @Override
              protected void updateItem(LocalDate value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : value.format(dates));
              }
            });
    scoreColumn.setCellValueFactory(
        value -> new ReadOnlyObjectWrapper<>(value.getValue().getScore()));
    scoreColumn.setCellFactory(
        column ->
            new TableCell<>() {
              @Override
              protected void updateItem(Integer value, boolean empty) {
                super.updateItem(value, empty);
                getStyleClass().removeIf(style -> style.startsWith("score-"));
                setText(empty || value == null ? null : value + " / 5");
                if (!empty && value != null) getStyleClass().add("score-" + value);
              }
            });
    commentColumn.setCellValueFactory(
        value ->
            new ReadOnlyStringWrapper(
                value.getValue().getComment() == null ? "" : value.getValue().getComment()));
    table
        .getSelectionModel()
        .selectedItemProperty()
        .addListener(
            (observable, oldValue, value) -> {
              selected = value;
              deleteButton.setDisable(value == null);
              if (value != null) {
                entryDate.setValue(value.getEntryDate());
                scoreBox.setValue(value.getScore());
                commentField.setText(value.getComment());
                formTitle.setText("Modifier l’entrée");
                saveButton.setText("Enregistrer les modifications");
              }
            });
    SortedList<EntreeHumeur> sortedItems = new SortedList<>(filteredItems);
    sortedItems.comparatorProperty().bind(table.comparatorProperty());
    table.setItems(sortedItems);
    searchField.textProperty().addListener((observable, previous, current) -> applyFilters());
    scoreFilter.getItems().setAll("Tous les scores", "1", "2", "3", "4", "5");
    scoreFilter.getSelectionModel().selectFirst();
    scoreFilter.valueProperty().addListener((observable, previous, current) -> applyFilters());
    newEntry();
    load();
  }

  private void applyFilters() {
    Integer previousId = selected == null ? null : selected.getId();
    int index = scoreFilter.getSelectionModel().getSelectedIndex();
    Integer score = index <= 0 ? null : index;
    filteredItems.setPredicate(entry -> Filters.moodMatches(entry, searchField.getText(), score));
    if (previousId != null
        && table.getItems().stream().noneMatch(item -> item.getId().equals(previousId))) newEntry();
  }

  @FXML
  private void resetFilters() {
    searchField.clear();
    scoreFilter.getSelectionModel().selectFirst();
    startDate.setValue(LocalDate.now().minusDays(29));
    endDate.setValue(LocalDate.now());
    load();
  }

  @FXML
  private void load() {
    LocalDate start = startDate.getValue(), end = endDate.getValue();
    if (start == null || end == null) {
      Async.message(errorLabel, "Choisissez les deux dates du filtre.");
      return;
    }
    Async.run(
        page,
        loading,
        errorLabel,
        () -> service.list(start, end),
        entries -> {
          loadedItems.setAll(entries);
          newEntry();
        });
  }

  @FXML
  private void newEntry() {
    table.getSelectionModel().clearSelection();
    selected = null;
    entryDate.setValue(LocalDate.now());
    scoreBox.setValue(3);
    commentField.clear();
    formTitle.setText("Nouvelle entrée");
    saveButton.setText("Enregistrer");
    deleteButton.setDisable(true);
    Async.message(dateError, "");
    Async.message(scoreError, "");
  }

  @FXML
  private void save() {
    Async.message(successLabel, "");
    LocalDate date = entryDate.getValue();
    Integer score = scoreBox.getValue();
    String comment = commentField.getText();
    Async.message(dateError, date == null ? "Choisissez une date." : "");
    Async.message(scoreError, score == null ? "Choisissez un score." : "");
    if (date == null || score == null) return;
    Integer id = selected == null ? null : selected.getId();
    Async.run(
        page,
        loading,
        errorLabel,
        () ->
            id == null
                ? service.create(date, score, comment)
                : service.update(id, date, score, comment),
        entry -> {
          AppLogger.info(
              MoodController.class,
              (id == null ? "Mood created id=" : "Mood updated id=") + entry.getId());
          Async.message(successLabel, "Entrée enregistrée.");
          load();
          MainController.refreshBadge();
        });
  }

  @FXML
  private void exportCsv() {
    FileChooser chooser = new FileChooser();
    chooser.setTitle("Exporter le journal d’humeur");
    chooser.setInitialFileName("humeurs-" + LocalDate.now() + ".csv");
    chooser
        .getExtensionFilters()
        .add(new FileChooser.ExtensionFilter("Fichier CSV (*.csv)", "*.csv"));
    java.io.File file = chooser.showSaveDialog(page.getScene().getWindow());
    if (file == null) return;
    exportTo(file.toPath());
  }

  private void exportTo(java.nio.file.Path target) {
    List<EntreeHumeur> entries = List.copyOf(table.getItems());
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          CsvExporter.exportMoods(entries, target);
          AppLogger.info(MoodController.class, "CSV export completed file=" + target.getFileName());
          return target.getFileName().toString();
        },
        name -> Async.message(successLabel, "Export enregistré : " + name));
  }

  @FXML
  private void delete() {
    Async.message(successLabel, "");
    if (selected == null) return;
    int id = selected.getId();
    if (!Dialogs.confirm(
        "Supprimer l’entrée",
        "L’entrée du " + selected.getEntryDate().format(dates) + " sera supprimée.",
        "Supprimer")) return;
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          service.delete(id);
          return true;
        },
        result -> {
          AppLogger.info(MoodController.class, "Mood deleted id=" + id);
          Async.message(successLabel, "Entrée supprimée.");
          load();
          MainController.refreshBadge();
        });
  }
}
