package outil;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import modele.EntreeHumeur;
import org.junit.jupiter.api.Test;

class FiltersTest {
  @Test
  void matchesWithoutCaseAndIgnoresQueryEdgeSpaces() {
    assertTrue(Filters.textMatches("Promenade et LECTURE", "  lecture  "));
  }

  @Test
  void acceptsEmptyQueriesEvenWhenTheTextIsNull() {
    assertTrue(Filters.textMatches(null, ""));
    assertTrue(Filters.textMatches(null, null));
  }

  @Test
  void rejectsMissingTextWhenSearchingForAWord() {
    assertFalse(Filters.textMatches(null, "lecture"));
  }

  @Test
  void combinesScoreAndCommentWithAnIntersection() {
    EntreeHumeur entry = new EntreeHumeur(1, LocalDate.of(2026, 12, 19), 4, "Lecture", 1);
    assertTrue(Filters.moodMatches(entry, "lecture", 4));
    assertFalse(Filters.moodMatches(entry, "lecture", 2));
    assertFalse(Filters.moodMatches(entry, "marche", 4));
  }

  @Test
  void acceptsAllScoresAndRetainsTheLoadedList() {
    List<EntreeHumeur> loaded =
        List.of(
            new EntreeHumeur(1, LocalDate.of(2026, 12, 19), 1, "Lecture", 1),
            new EntreeHumeur(2, LocalDate.of(2026, 12, 18), 5, "Promenade", 1));
    assertEquals(2, loaded.stream().filter(entry -> Filters.moodMatches(entry, "", null)).count());
    assertEquals(
        1, loaded.stream().filter(entry -> Filters.moodMatches(entry, "lecture", null)).count());
    assertEquals(2, loaded.size());
  }

  @Test
  void rejectsANullEntry() {
    assertFalse(Filters.moodMatches(null, "", null));
  }
}
