package ru.repetitio.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.SettingsDto;
import ru.repetitio.security.AuthUser;
import ru.repetitio.service.SettingsService;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping
    public SettingsDto get(@AuthenticationPrincipal AuthUser user) {
        return settingsService.get(user.id());
    }

    @PutMapping
    public SettingsDto update(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody SettingsDto request) {
        return settingsService.update(user.id(), request);
    }
}
