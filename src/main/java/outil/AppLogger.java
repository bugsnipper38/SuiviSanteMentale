package outil;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/** Central logging configuration; callers pass event names and IDs, never credentials or hashes. */
public final class AppLogger {
  private static final Logger LOG = Logger.getLogger("org.mentalhealth");
  private static boolean initialized;

  private AppLogger() {}

  public static synchronized void initialize() {
    if (initialized) return;
    initialized = true;
    LOG.setUseParentHandlers(false);
    LOG.setLevel(Level.INFO);
    Formatter formatter =
        new Formatter() {
          private final DateTimeFormatter date =
              DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

          @Override
          public String format(LogRecord record) {
            String text =
                date.format(record.getInstant())
                    + " "
                    + record.getLevel().getName()
                    + " "
                    + record.getSourceClassName()
                    + " "
                    + clean(formatMessage(record))
                    + System.lineSeparator();
            if (record.getThrown() != null) {
              StringWriter trace = new StringWriter();
              record.getThrown().printStackTrace(new PrintWriter(trace));
              text += trace;
            }
            return text.replaceAll("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}", "[REDACTED_HASH]");
          }
        };
    ConsoleHandler console = new ConsoleHandler();
    configure(console, formatter);
    LOG.addHandler(console);
    try {
      Files.createDirectories(Path.of("logs"));
      FileHandler file = new FileHandler("logs/app.log", 1024 * 1024, 3, true);
      configure(file, formatter);
      LOG.addHandler(file);
    } catch (IOException | SecurityException error) {
      warning(AppLogger.class, "File logging unavailable; console logging remains active", error);
    }
  }

  private static void configure(Handler handler, Formatter formatter) {
    handler.setFormatter(formatter);
    handler.setLevel(Level.ALL);
    try {
      handler.setEncoding("UTF-8");
    } catch (java.io.UnsupportedEncodingException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  public static void info(Class<?> source, String message) {
    initialize();
    LOG.logp(Level.INFO, source.getName(), "", clean(message));
  }

  public static void warning(Class<?> source, String message, Throwable cause) {
    initialize();
    LOG.logp(Level.WARNING, source.getName(), "", clean(message), cause);
  }

  private static String clean(String text) {
    return text.replace('\r', ' ').replace('\n', ' ').replace('\t', ' ');
  }

  public static synchronized void close() {
    for (Handler handler : LOG.getHandlers()) {
      handler.close();
      LOG.removeHandler(handler);
    }
    initialized = false;
  }
}
