package controller;

import java.time.format.DateTimeFormatter;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import modele.Alerte;
import outil.AppLogger;
import service.AlerteService;
import session.Session;
import ui.Async;
import ui.Dialogs;
import ui.ErrorMapper;

public class AlertController {
  private AlerteService service;
  @FXML private VBox page;
  @FXML private TableView<Alerte> table;
  @FXML private TableColumn<Alerte, String> dateColumn, messageColumn, statusColumn;
  @FXML private CheckBox unreadOnly;
  @FXML private Label errorLabel, successLabel;
  @FXML private ProgressIndicator loading;
  @FXML private Button readButton, deleteButton;

  @FXML
  private void initialize() {
    service = Session.getInstance().getAlerts();
    dateColumn.setCellValueFactory(
        value ->
            new ReadOnlyStringWrapper(
                value
                    .getValue()
                    .getCreatedAt()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))));
    messageColumn.setCellValueFactory(
        value -> new ReadOnlyStringWrapper(ErrorMapper.alertText(value.getValue().getMessage())));
    messageColumn.setCellFactory(
        column ->
            new TableCell<>() {
              @Override
              protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty ? null : value);
                setTooltip(empty || value == null ? null : new Tooltip(value));
              }
            });
    statusColumn.setCellValueFactory(
        value -> new ReadOnlyStringWrapper(value.getValue().isRead() ? "Lue" : "Non lue"));
    table
        .getSelectionModel()
        .selectedItemProperty()
        .addListener(
            (observable, oldValue, value) -> {
              readButton.setDisable(value == null || value.isRead());
              deleteButton.setDisable(value == null);
            });
    checkAlerts();
  }

  @FXML
  private void checkAlerts() {
    boolean filter = unreadOnly.isSelected();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          var previous =
              service.list(false).stream()
                  .map(Alerte::getId)
                  .collect(java.util.stream.Collectors.toSet());
          for (Alerte alert : service.checkAutomaticAlerts())
            if (!previous.contains(alert.getId()))
              AppLogger.info(AlertController.class, "Automatic alert created id=" + alert.getId());
          return service.list(filter);
        },
        values -> {
          table.getItems().setAll(values);
          MainController.refreshBadge();
        });
  }

  @FXML
  private void load() {
    boolean filter = unreadOnly.isSelected();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> service.list(filter),
        values -> {
          table.getItems().setAll(values);
          MainController.refreshBadge();
        });
  }

  @FXML
  private void markRead() {
    Async.message(successLabel, "");
    Alerte alert = table.getSelectionModel().getSelectedItem();
    if (alert == null) return;
    int id = alert.getId();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          service.markAsRead(id);
          AppLogger.info(AlertController.class, "Alert marked as read id=" + id);
          return true;
        },
        result -> {
          Async.message(successLabel, "Alerte marquée comme lue.");
          load();
        });
  }

  @FXML
  private void delete() {
    Async.message(successLabel, "");
    Alerte alert = table.getSelectionModel().getSelectedItem();
    if (alert == null) return;
    int id = alert.getId();
    if (!Dialogs.confirm(
        "Supprimer l’alerte", "Cette alerte sera retirée de votre compte.", "Supprimer")) return;
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          service.delete(id);
          AppLogger.info(AlertController.class, "Alert deleted id=" + id);
          return true;
        },
        result -> {
          Async.message(successLabel, "Alerte supprimée.");
          load();
        });
  }
}
