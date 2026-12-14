package ru.repetitio.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.StatsDto;
import ru.repetitio.security.AuthUser;
import ru.repetitio.service.StatsService;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping
    public StatsDto getStats(@AuthenticationPrincipal AuthUser user) {
        return statsService.getStats(user.id());
    }
}
