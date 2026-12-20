package ui;

import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import javafx.concurrent.Task;
import javafx.scene.Node;
import javafx.scene.control.Label;
import outil.AppLogger;

public final class Async {
  private static final ExecutorService EXECUTOR =
      Executors.newSingleThreadExecutor(
          action -> {
            Thread thread = new Thread(action, "database-ui-worker");
            thread.setDaemon(true);
            return thread;
          });
  private static final Set<Task<?>> TASKS = ConcurrentHashMap.newKeySet();
  private static final AtomicLong GENERATION = new AtomicLong();

  private Async() {}

  public static <T> void run(
      Node form, Node loading, Label error, Callable<T> action, Consumer<T> success) {
    run(form, loading, error, action, success, cause -> {});
  }

  public static <T> void run(
      Node form,
      Node loading,
      Label error,
      Callable<T> action,
      Consumer<T> success,
      Consumer<Throwable> failure) {
    long generation = GENERATION.get();
    if (form != null) form.setDisable(true);
    visible(loading, true);
    message(error, "");
    Task<T> task =
        new Task<>() {
          @Override
          protected T call() throws Exception {
            return action.call();
          }
        };
    Runnable finish =
        () -> {
          TASKS.remove(task);
          if (form != null) form.setDisable(false);
          visible(loading, false);
        };
    task.setOnSucceeded(
        event -> {
          finish.run();
          if (generation == GENERATION.get())
            try {
              success.accept(task.getValue());
            } catch (RuntimeException cause) {
              AppLogger.warning(Async.class, "UI completion failed", cause);
              message(error, ErrorMapper.toFrench(cause));
            }
        });
    task.setOnFailed(
        event -> {
          finish.run();
          AppLogger.warning(Async.class, "Background operation failed", task.getException());
          if (generation == GENERATION.get()) {
            message(error, ErrorMapper.toFrench(task.getException()));
            failure.accept(task.getException());
          }
        });
    task.setOnCancelled(event -> finish.run());
    TASKS.add(task);
    EXECUTOR.submit(task);
  }

  public static void message(Label label, String text) {
    if (label == null) return;
    label.setText(text == null ? "" : text);
    label.setVisible(text != null && !text.isBlank());
    label.setManaged(label.isVisible());
  }

  public static void visible(Node node, boolean value) {
    if (node != null) {
      node.setVisible(value);
      node.setManaged(value);
    }
  }

  public static void cancelAll() {
    GENERATION.incrementAndGet();
    for (Task<?> task : TASKS) task.cancel(true);
    TASKS.clear();
  }

  public static void shutdown() {
    cancelAll();
    EXECUTOR.shutdownNow();
  }
}
