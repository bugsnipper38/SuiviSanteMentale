package controller;

import application.MentalHealthApplication;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import outil.AppLogger;
import service.UtilisateurService;
import session.Session;
import ui.Async;
import ui.Dialogs;

public final class ProfileController {
  @FXML private VBox page;
  @FXML private TextField nameField;
  @FXML private TextField emailField;
  @FXML private PasswordField currentPassword;
  @FXML private PasswordField newPassword;
  @FXML private PasswordField deletePassword;
  @FXML private Label nameError;
  @FXML private Label emailError;
  @FXML private Label currentPasswordError;
  @FXML private Label newPasswordError;
  @FXML private Label deletePasswordError;
  @FXML private Label errorLabel;
  @FXML private Label successLabel;
  @FXML private ProgressIndicator loading;

  @FXML
  private void initialize() {
    nameField.setText(Session.getInstance().getUser().getName());
    emailField.setText(Session.getInstance().getUser().getEmail());
  }

  @FXML
  private void saveProfile() {
    clearMessages();
    String name = nameField.getText();
    String email = emailField.getText();
    Async.message(nameError, name.isBlank() ? "Indiquez votre nom." : "");
    Async.message(emailError, email.isBlank() ? "Indiquez votre courriel." : "");
    if (name.isBlank() || email.isBlank()) return;
    int userId = Session.getInstance().getUser().getId();
    UtilisateurService users = Session.getInstance().getUsers();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> users.updateProfile(userId, name, email),
        user -> {
          AppLogger.info(ProfileController.class, "Profile updated userId=" + user.getId());
          Session.getInstance().updateUser(user);
          nameField.setText(user.getName());
          emailField.setText(user.getEmail());
          MainController.refreshName();
          Async.message(successLabel, "Profil enregistré.");
        });
  }

  @FXML
  private void changePassword() {
    clearMessages();
    String current = currentPassword.getText();
    String next = newPassword.getText();
    Async.message(
        currentPasswordError, current.isEmpty() ? "Indiquez le mot de passe actuel." : "");
    Async.message(newPasswordError, next.isEmpty() ? "Indiquez le nouveau mot de passe." : "");
    if (current.isEmpty() || next.isEmpty()) return;
    int userId = Session.getInstance().getUser().getId();
    UtilisateurService users = Session.getInstance().getUsers();
    currentPassword.clear();
    newPassword.clear();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          users.changePassword(userId, current, next);
          AppLogger.info(ProfileController.class, "Password changed userId=" + userId);
          return null;
        },
        unused -> Async.message(successLabel, "Mot de passe modifié."));
  }

  @FXML
  private void deleteAccount() {
    clearMessages();
    String password = deletePassword.getText();
    Async.message(deletePasswordError, password.isEmpty() ? "Indiquez votre mot de passe." : "");
    if (password.isEmpty()) return;
    if (!Dialogs.confirm(
        "Supprimer le compte",
        "Le compte, le journal, les habitudes, les rappels et les alertes seront supprimés"
            + " définitivement.",
        "Supprimer le compte")) return;
    int userId = Session.getInstance().getUser().getId();
    UtilisateurService users = Session.getInstance().getUsers();
    deletePassword.clear();
    Async.run(
        page,
        loading,
        errorLabel,
        () -> {
          users.deleteAccount(userId, password);
          AppLogger.info(ProfileController.class, "Account deleted userId=" + userId);
          return null;
        },
        unused -> MentalHealthApplication.logout());
  }

  private void clearMessages() {
    for (Label label :
        new Label[] {
          nameError,
          emailError,
          currentPasswordError,
          newPasswordError,
          deletePasswordError,
          errorLabel,
          successLabel
        }) {
      Async.message(label, "");
    }
  }
}
