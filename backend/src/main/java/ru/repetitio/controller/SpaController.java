package ru.repetitio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Если фронтенд собран в resources/static, то при обновлении страницы
 * на адресе вроде /study сервер должен отдать index.html, а дальше маршрут обработает React.
 */
@Controller
public class SpaController {

    @GetMapping({"/study", "/quiz", "/cards", "/decks", "/library", "/library/{id}", "/stats", "/settings",
            "/admin", "/admin/dictionaries/{id}", "/login", "/register"})
    public String index() {
        return "forward:/index.html";
    }
}
