package ru.repetitio;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StudyApiTest extends ApiTestBase {

    @Test
    void cardLifecycle() throws Exception {
        String token = registerNewUser();

        JsonNode card = postJson("/api/cards", token,
                Map.of("word", "serendipity", "translation", "счастливая случайность", "example", "It was pure serendipity."));
        long id = card.get("id").asLong();
        assertEquals("NEW", card.get("status").asText());

        JsonNode updated = putJson("/api/cards/" + id, token, Map.of("word", "serendipity", "translation", "интуитивная прозорливость"));
        assertEquals("интуитивная прозорливость", updated.get("translation").asText());
        assertTrue(updated.get("example").isNull());

        JsonNode queue = getJson("/api/study/queue", token);
        assertEquals(1, queue.get("newCount").asInt());
        assertEquals(3 * 24 * 60, queue.get("cards").get(0).get("intervals").get("GOOD").asInt());

        Instant before = Instant.now();
        JsonNode reviewed = postJson("/api/study/review", token, Map.of("cardId", id, "rating", "GOOD"));
        assertEquals("REVIEW", reviewed.get("status").asText());
        Instant next = Instant.parse(reviewed.get("nextReviewAt").asText());
        assertTrue(Duration.between(before.plus(3, ChronoUnit.DAYS), next).abs().toSeconds() < 60);

        assertEquals(0, getJson("/api/study/queue", token).get("cards").size());
        assertEquals(1, getJson("/api/cards/" + id + "/history", token).size());

        JsonNode stats = getJson("/api/stats", token);
        assertEquals(1, stats.get("totalCards").asInt());
        assertEquals(1, stats.get("reviewCards").asInt());
        assertEquals(1, stats.get("totalReviews").asInt());
        assertEquals(1, stats.get("successfulReviews").asInt());
        assertEquals(1, stats.get("currentStreak").asInt());
        assertEquals(30, stats.get("activity").size());

        deleteOk("/api/cards/" + id, token);
        assertEquals(0, getJson("/api/cards", token).size());
    }

    @Test
    void forgottenCardReturnsInTenMinutes() throws Exception {
        String token = registerNewUser();
        long id = postJson("/api/cards", token, Map.of("word", "ubiquitous", "translation", "вездесущий")).get("id").asLong();

        JsonNode reviewed = postJson("/api/study/review", token, Map.of("cardId", id, "rating", "AGAIN"));

        assertEquals("LEARNING", reviewed.get("status").asText());
        assertEquals(10, reviewed.get("intervalMinutes").asInt());
        assertEquals(1, getJson("/api/study/summary", token).get("reviewedToday").asInt());
    }

    @Test
    void userCannotChangeSomeoneElsesCard() throws Exception {
        String owner = registerNewUser();
        String stranger = registerNewUser();
        long id = postJson("/api/cards", owner, Map.of("word", "private", "translation", "личный")).get("id").asLong();

        mvc.perform(auth(put("/api/cards/" + id), stranger)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"word\": \"hacked\", \"translation\": \"взлом\"}"))
                .andExpect(status().isNotFound());
        assertEquals(0, getJson("/api/cards", stranger).size());
    }

    @Test
    void cardValidation() throws Exception {
        String token = registerNewUser();

        mvc.perform(auth(post("/api/cards"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"word\": \"  \", \"translation\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.word").exists())
                .andExpect(jsonPath("$.errors.translation").exists());
    }

    @Test
    void offlineAnswersAreSynchronized() throws Exception {
        String token = registerNewUser();
        long first = postJson("/api/cards", token, Map.of("word", "one", "translation", "один")).get("id").asLong();
        long second = postJson("/api/cards", token, Map.of("word", "two", "translation", "два")).get("id").asLong();
        Instant hourAgo = Instant.now().minus(1, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

        List<Map<String, Object>> reviews = List.of(
                Map.of("cardId", first, "rating", "GOOD", "reviewedAt", hourAgo.toString()),
                Map.of("cardId", second, "rating", "AGAIN", "reviewedAt", hourAgo.toString()),
                Map.of("cardId", 999999, "rating", "GOOD"));
        JsonNode result = postJson("/api/study/sync", token, Map.of("reviews", reviews));
        assertEquals(2, result.get("applied").asInt());
        assertEquals(1, result.get("skipped").asInt());

        // интервал отсчитывается от времени ответа, а не от времени синхронизации
        JsonNode cards = getJson("/api/cards", token);
        for (JsonNode card : cards) {
            if (card.get("id").asLong() == first) {
                assertEquals(hourAgo.plus(3, ChronoUnit.DAYS), Instant.parse(card.get("nextReviewAt").asText()));
            }
        }

        // повторная отправка тех же ответов ничего не меняет
        JsonNode again = postJson("/api/study/sync", token, Map.of("reviews", reviews.subList(0, 2)));
        assertEquals(0, again.get("applied").asInt());
        assertEquals(2, again.get("skipped").asInt());
    }

    @Test
    void newCardsAreLimitedPerDay() throws Exception {
        String token = registerNewUser();
        JsonNode settings = getJson("/api/settings", token);
        Map<String, Object> changed = objectMapper.convertValue(settings, Map.class);
        changed.put("newCardsPerDay", 2);
        putJson("/api/settings", token, changed);

        for (String word : List.of("alpha", "beta", "gamma")) {
            postJson("/api/cards", token, Map.of("word", word, "translation", word));
        }

        JsonNode queue = getJson("/api/study/queue", token);
        assertEquals(2, queue.get("newCount").asInt());
        assertEquals("alpha", queue.get("cards").get(0).get("word").asText());
    }

    @Test
    void decksAndDictionaries() throws Exception {
        String token = registerNewUser();

        JsonNode sets = getJson("/api/dictionaries", token);
        assertEquals(5, sets.size());
        long setId = sets.get(0).get("id").asLong();

        JsonNode imported = postJson("/api/dictionaries/" + setId + "/import", token, Map.of());
        assertEquals(20, imported.get("added").asInt());
        JsonNode importedAgain = postJson("/api/dictionaries/" + setId + "/import", token, Map.of());
        assertEquals(0, importedAgain.get("added").asInt());
        assertEquals(20, importedAgain.get("skipped").asInt());

        JsonNode decks = getJson("/api/decks", token);
        assertEquals(1, decks.size());
        assertEquals(20, decks.get(0).get("cardCount").asInt());
        assertTrue(getJson("/api/dictionaries", token).get(0).get("added").asBoolean());

        long deckId = decks.get(0).get("id").asLong();
        deleteOk("/api/decks/" + deckId + "?withCards=true", token);
        assertEquals(0, getJson("/api/cards", token).size());
    }

    @Test
    void dictionaryPageShowsThatItIsAdded() throws Exception {
        String token = registerNewUser();
        long setId = getJson("/api/dictionaries", token).get(0).get("id").asLong();

        JsonNode before = getJson("/api/dictionaries/" + setId, token);
        assertTrue(!before.get("added").asBoolean());
        assertEquals("/ˈlʌɡɪdʒ/", before.get("words").get(0).get("transcription").asText());

        postJson("/api/dictionaries/" + setId + "/import", token, Map.of());
        assertTrue(getJson("/api/dictionaries/" + setId, token).get("added").asBoolean());
        // транскрипция переносится в карточки
        assertEquals("/ˈlʌɡɪdʒ/", getJson("/api/cards", token).get(19).get("transcription").asText());
    }

    @Test
    void readdingDictionaryCollectsCardsBackIntoDeck() throws Exception {
        String token = registerNewUser();
        long setId = getJson("/api/dictionaries", token).get(0).get("id").asLong();
        postJson("/api/dictionaries/" + setId + "/import", token, Map.of());

        // набор удалили, а карточки оставили - они остались без набора
        long deckId = getJson("/api/decks", token).get(0).get("id").asLong();
        deleteOk("/api/decks/" + deckId, token);

        JsonNode result = postJson("/api/dictionaries/" + setId + "/import", token, Map.of());
        assertEquals(0, result.get("added").asInt());
        assertEquals(20, result.get("moved").asInt());
        assertEquals(20, getJson("/api/decks", token).get(0).get("cardCount").asInt());
    }

    @Test
    void customFirstIntervals() throws Exception {
        String token = registerNewUser();
        Map<String, Object> settings = objectMapper.convertValue(getJson("/api/settings", token), Map.class);

        // «Сложно» не может откладывать слово дольше, чем «Хорошо»
        settings.put("hardDays", 5);
        mvc.perform(auth(put("/api/settings"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settings)))
                .andExpect(status().isBadRequest());

        settings.put("againMinutes", 5);
        settings.put("hardDays", 2);
        settings.put("goodDays", 4);
        settings.put("easyDays", 10);
        putJson("/api/settings", token, settings);

        long id = postJson("/api/cards", token, Map.of("word", "bargain", "translation", "выгодная покупка")).get("id").asLong();
        JsonNode intervals = getJson("/api/study/queue", token).get("cards").get(0).get("intervals");
        assertEquals(5, intervals.get("AGAIN").asInt());
        assertEquals(4 * 24 * 60, intervals.get("GOOD").asInt());

        JsonNode reviewed = postJson("/api/study/review", token, Map.of("cardId", id, "rating", "EASY"));
        assertEquals(10 * 24 * 60, reviewed.get("intervalMinutes").asInt());
    }

    @Test
    void forgottenCardCanBeRepeatedSlightlyEarly() throws Exception {
        String token = registerNewUser();
        long id = postJson("/api/cards", token, Map.of("word", "reluctant", "translation", "неохотный")).get("id").asLong();
        postJson("/api/study/review", token, Map.of("cardId", id, "rating", "AGAIN"));

        // срок через 10 минут, но в очередь карточка уже попадает (learn-ahead)
        JsonNode queue = getJson("/api/study/queue", token);
        assertEquals(1, queue.get("dueCount").asInt());
        assertEquals(id, queue.get("cards").get(0).get("id").asLong());
    }
}
