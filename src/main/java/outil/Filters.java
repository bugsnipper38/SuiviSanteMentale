package outil;

import java.util.Locale;
import modele.EntreeHumeur;

/** Pure predicates shared by live filtering and unit tests. */
public final class Filters {
  private Filters() {}

  public static boolean textMatches(String text, String query) {
    String expected = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
    return expected.isEmpty() || (text != null && text.toLowerCase(Locale.ROOT).contains(expected));
  }

  public static boolean moodMatches(EntreeHumeur entry, String query, Integer score) {
    return entry != null
        && (score == null || score.intValue() == entry.getScore())
        && textMatches(entry.getComment(), query);
  }
}
