package ru.repetitio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Общая часть интеграционных тестов: поднимается весь контекст приложения
 * с базой H2 в памяти, запросы идут через MockMvc вместе с фильтрами безопасности.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestBase {

    protected static final String PASSWORD = "secret123";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper objectMapper;

    protected static String uniqueEmail() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
    }

    protected String register(String email) throws Exception {
        String body = """
                {"email": "%s", "password": "%s", "targetLanguage": "en", "timezone": "Europe/Moscow"}
                """.formatted(email, PASSWORD);
        MvcResult result = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return json(result).get("token").asText();
    }

    protected String registerNewUser() throws Exception {
        return register(uniqueEmail());
    }

    protected JsonNode json(MvcResult result) throws Exception {
        // читаем байты, а не строку: у MockHttpServletResponse кодировка по умолчанию не UTF-8
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    protected JsonNode getJson(String url, String token) throws Exception {
        return json(mvc.perform(auth(get(url), token)).andExpect(status().isOk()).andReturn());
    }

    protected JsonNode postJson(String url, String token, Object body) throws Exception {
        return json(mvc.perform(auth(post(url), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().is2xxSuccessful())
                .andReturn());
    }

    protected JsonNode putJson(String url, String token, Object body) throws Exception {
        return json(mvc.perform(auth(put(url), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn());
    }

    protected void deleteOk(String url, String token) throws Exception {
        mvc.perform(auth(delete(url), token)).andExpect(status().isNoContent());
    }

    protected static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }
}
