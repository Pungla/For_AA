package ru.repetitio;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminApiTest extends ApiTestBase {

    // этот адрес указан в app.admin-emails тестового профиля
    private static final String ADMIN_EMAIL = "admin@test.local";

    @Test
    void regularUserHasNoAccess() throws Exception {
        String token = registerNewUser();

        mvc.perform(auth(get("/api/admin/overview"), token)).andExpect(status().isForbidden());
        mvc.perform(auth(post("/api/admin/dictionaries"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"language\": \"en\", \"nativeLanguage\": \"ru\", \"title\": \"Взлом\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminSeesOverviewAndUsers() throws Exception {
        String token = adminToken();

        JsonNode overview = getJson("/api/admin/overview", token);
        assertTrue(overview.get("users").asLong() >= 1);
        assertEquals(10, overview.get("dictionarySets").asLong());

        JsonNode users = getJson("/api/admin/users", token);
        boolean found = false;
        for (JsonNode user : users) {
            if (ADMIN_EMAIL.equals(user.get("email").asText())) {
                found = true;
                assertEquals("ADMIN", user.get("role").asText());
            }
        }
        assertTrue(found);
    }

    @Test
    void adminEditsDictionaries() throws Exception {
        String admin = adminToken();
        String user = registerNewUser();

        JsonNode set = postJson("/api/admin/dictionaries", admin, Map.of(
                "language", "en", "nativeLanguage", "ru", "title", "Погода", "level", "A2"));
        long setId = set.get("id").asLong();
        JsonNode word = postJson("/api/admin/dictionaries/" + setId + "/words", admin, Map.of(
                "word", "drizzle", "translation", "морось", "transcription", "/ˈdrɪzl/"));
        putJson("/api/admin/words/" + word.get("id").asLong(), admin, Map.of(
                "word", "drizzle", "translation", "мелкий дождь, морось", "transcription", "/ˈdrɪzl/"));

        // новый словарь сразу виден пользователям
        JsonNode details = getJson("/api/dictionaries/" + setId, user);
        assertEquals("мелкий дождь, морось", details.get("words").get(0).get("translation").asText());

        deleteOk("/api/admin/words/" + word.get("id").asLong(), admin);
        assertEquals(0, getJson("/api/admin/dictionaries/" + setId, admin).get("words").size());
        deleteOk("/api/admin/dictionaries/" + setId, admin);
        mvc.perform(auth(get("/api/dictionaries/" + setId), user)).andExpect(status().isNotFound());
    }

    private String adminToken() throws Exception {
        MvcResult login = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"%s\", \"password\": \"%s\"}".formatted(ADMIN_EMAIL, PASSWORD)))
                .andReturn();
        if (login.getResponse().getStatus() == 200) {
            return json(login).get("token").asText();
        }
        return register(ADMIN_EMAIL);
    }
}
