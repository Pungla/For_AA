package ru.repetitio.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.ProfileRequest;
import ru.repetitio.dto.UserDto;
import ru.repetitio.security.AuthUser;
import ru.repetitio.service.UserService;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @GetMapping
    public UserDto getProfile(@AuthenticationPrincipal AuthUser user) {
        return userService.getProfile(user.id());
    }

    @PutMapping
    public UserDto updateProfile(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ProfileRequest request) {
        return userService.updateProfile(user.id(), request);
    }
}
