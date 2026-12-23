package ru.homeinventory.search;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SearchQueryTest {

    @Test
    void normalizesCaseAndSpaces() {
        SearchQuery q = SearchQuery.parse("   Картридж   35  ММ ");
        assertEquals("%картридж 35 мм%", q.phrase());
        assertEquals(List.of("%картридж%", "%35%", "%мм%"), q.tokens());
    }

    @Test
    void escapesLikeWildcards() {
        SearchQuery q = SearchQuery.parse("100%_a\\b");
        assertEquals("%100\\%\\_a\\\\b%", q.phrase());
    }

    @Test
    void blankAndNullAreEmpty() {
        assertTrue(SearchQuery.parse("   ").isEmpty());
        assertTrue(SearchQuery.parse(null).isEmpty());
        assertFalse(SearchQuery.parse("GU10").isEmpty());
    }

    @Test
    void limitsTokensAndLength() {
        SearchQuery q = SearchQuery.parse("a b c d e f g h i j k");
        assertEquals(SearchQuery.MAX_TOKENS, q.tokens().size());
        assertTrue(SearchQuery.parse("x".repeat(1000)).phrase().length() <= SearchQuery.MAX_LENGTH + 2);
    }
}
