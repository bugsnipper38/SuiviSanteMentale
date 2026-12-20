package session;

import dao.*;
import java.time.Clock;
import modele.Utilisateur;
import outil.DatabaseConnection;
import service.*;

public final class Session {
  private static final Session INSTANCE = new Session();
  private volatile Utilisateur user;
  private UtilisateurService users;
  private HumeurService moods;
  private HabitudeService habits;
  private RappelService reminders;
  private AlerteService alerts;
  private StatisticsService statistics;

  private Session() {}

  public static Session getInstance() {
    return INSTANCE;
  }

  public UtilisateurService users() {
    return new UtilisateurService(new UtilisateurDaoJdbc(new DatabaseConnection()));
  }

  public synchronized void open(Utilisateur authenticatedUser) {
    DatabaseConnection connections = new DatabaseConnection();
    Clock clock = Clock.systemDefaultZone();
    int id = authenticatedUser.getId();
    EntreeHumeurDao moodDao = new EntreeHumeurDaoJdbc(connections);
    HabitudeDao habitDao = new HabitudeDaoJdbc(connections);
    SuiviHabitudeDao trackingDao = new SuiviHabitudeDaoJdbc(connections);
    RappelDao reminderDao = new RappelDaoJdbc(connections);
    AlerteService alertService =
        new AlerteService(id, new AlerteDaoJdbc(connections), moodDao, reminderDao, clock);
    users = new UtilisateurService(new UtilisateurDaoJdbc(connections));
    moods = new HumeurService(id, moodDao, alertService, clock);
    habits = new HabitudeService(id, habitDao, trackingDao, clock);
    reminders = new RappelService(id, reminderDao, clock);
    alerts = alertService;
    statistics = new StatisticsService(id, moodDao, habitDao, trackingDao, clock);
    user = authenticatedUser;
  }

  public Utilisateur getUser() {
    return user;
  }

  public void updateUser(Utilisateur updated) {
    user = updated;
  }

  public UtilisateurService getUsers() {
    requireUser();
    return users;
  }

  public HumeurService getMoods() {
    requireUser();
    return moods;
  }

  public HabitudeService getHabits() {
    requireUser();
    return habits;
  }

  public RappelService getReminders() {
    requireUser();
    return reminders;
  }

  public AlerteService getAlerts() {
    requireUser();
    return alerts;
  }

  public StatisticsService getStatistics() {
    requireUser();
    return statistics;
  }

  private void requireUser() {
    if (user == null) throw new IllegalStateException("No authenticated session.");
  }

  public synchronized void logout() {
    user = null;
    users = null;
    moods = null;
    habits = null;
    reminders = null;
    alerts = null;
    statistics = null;
  }
}
