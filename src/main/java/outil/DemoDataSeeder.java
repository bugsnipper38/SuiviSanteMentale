package outil;

import dao.*;
import exception.DuplicateException;
import exception.ValidationException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import modele.Habitude;
import modele.Rappel;
import modele.Utilisateur;
import service.*;

/**
 * Creates one fictional account through the existing services; an authenticated account is left
 * intact.
 */
public final class DemoDataSeeder {
  private static final String EMAIL = "demo@example.com";
  private static final String PASSWORD = "Demo2026!";

  public record SeedResult(Utilisateur user, boolean created) {}

  private DemoDataSeeder() {}

  public static void main(String[] args) {
    AppLogger.initialize();
    try {
      SeedResult result = seed(Clock.systemDefaultZone());
      System.out.println(
          result.created()
              ? "Compte démo créé : 30 humeurs, 4 habitudes, 120 suivis et 3 rappels."
              : "Le compte démo existe déjà : aucune donnée ajoutée.");
    } catch (RuntimeException error) {
      AppLogger.warning(DemoDataSeeder.class, "Demo data initialization failed", error);
      System.err.println(
          "Création du compte démo impossible. Vérifiez la configuration et les journaux.");
      throw error;
    } finally {
      AppLogger.close();
    }
  }

  public static SeedResult seed(Clock clock) {
    DatabaseConnection connections = new DatabaseConnection();
    UtilisateurService users = new UtilisateurService(new UtilisateurDaoJdbc(connections));
    try {
      return new SeedResult(users.authenticate(EMAIL, PASSWORD), false);
    } catch (ValidationException accountMissingOrDifferentPassword) {
      // Only an authentication refusal permits account creation; connectivity errors must
      // propagate.
    }
    Utilisateur user;
    try {
      user = users.create("Compte démo", EMAIL, PASSWORD);
    } catch (DuplicateException existingAccount) {
      return new SeedResult(users.authenticate(EMAIL, PASSWORD), false);
    }
    try {
      int userId = user.getId();
      EntreeHumeurDao moodsDao = new EntreeHumeurDaoJdbc(connections);
      RappelDao remindersDao = new RappelDaoJdbc(connections);
      AlerteService alerts =
          new AlerteService(userId, new AlerteDaoJdbc(connections), moodsDao, remindersDao, clock);
      HumeurService moods = new HumeurService(userId, moodsDao, alerts, clock);
      HabitudeService habits =
          new HabitudeService(
              userId,
              new HabitudeDaoJdbc(connections),
              new SuiviHabitudeDaoJdbc(connections),
              clock);
      RappelService reminders = new RappelService(userId, remindersDao, clock);
      LocalDate today = LocalDate.now(clock);
      int[] scores = {
        4, 3, 4, 3, 5, 4, 4, 3, 2, 4, 3, 4, 1, 2, 1, 3, 4, 5, 3, 4, 2, 3, 4, 5, 4, 3, 2, 3, 4, 4
      };
      // Insert today first so historical fixtures do not produce obsolete absence alerts.
      for (int offset = 0; offset < scores.length; offset++) {
        var entry =
            moods.create(
                today.minusDays(offset),
                scores[offset],
                offset % 3 == 0
                    ? "Journée calme ; promenade et lecture."
                    : "Saisie du compte démo.");
        AppLogger.info(DemoDataSeeder.class, "Demo mood created id=" + entry.getId());
      }
      String[] names = {
        "Marcher 20 minutes",
        "Boire de l’eau",
        "Lire quelques pages",
        "Garder une heure de coucher régulière"
      };
      for (int index = 0; index < names.length; index++) {
        Habitude habit = habits.create(names[index], "Habitude fictive pour la démonstration.");
        AppLogger.info(DemoDataSeeder.class, "Demo habit created id=" + habit.getId());
        for (int offset = 0; offset < 30; offset++) {
          habits.recordTracking(habit.getId(), today.minusDays(offset), (offset + index) % 4 != 0);
        }
      }
      List<Rappel> createdReminders = new ArrayList<>();
      String[] titles = {
        "Prévoir une promenade", "Faire une pause", "Compléter le journal d’humeur"
      };
      LocalTime[] times = {LocalTime.of(9, 0), LocalTime.of(14, 0), LocalTime.of(20, 30)};
      for (int index = 0; index < titles.length; index++) {
        Rappel reminder = reminders.create(titles[index], times[index]);
        createdReminders.add(reminder);
        AppLogger.info(DemoDataSeeder.class, "Demo reminder created id=" + reminder.getId());
      }
      alerts.create("Compte démo : consultez les statistiques des 30 derniers jours.", null);
      alerts.create("Exemple d’alerte liée au journal du soir.", createdReminders.get(2).getId());
      alerts.checkAutomaticAlerts();
      AppLogger.info(DemoDataSeeder.class, "Demo account initialized userId=" + userId);
      return new SeedResult(user, true);
    } catch (RuntimeException error) {
      // Only the account created by this invocation is removed if fixture creation fails.
      try {
        users.deleteAccount(user.getId(), PASSWORD);
      } catch (RuntimeException cleanupError) {
        error.addSuppressed(cleanupError);
      }
      throw error;
    }
  }
}
