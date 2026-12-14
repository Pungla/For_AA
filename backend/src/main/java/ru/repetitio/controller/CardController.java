package ru.repetitio.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.CardDto;
import ru.repetitio.dto.CardRequest;
import ru.repetitio.dto.ReviewHistoryDto;
import ru.repetitio.security.AuthUser;
import ru.repetitio.service.CardService;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;

    @GetMapping
    public List<CardDto> getCards(@AuthenticationPrincipal AuthUser user) {
        return cardService.getCards(user.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardDto create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody CardRequest request) {
        return cardService.create(user.id(), request);
    }

    @PutMapping("/{id}")
    public CardDto update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                          @Valid @RequestBody CardRequest request) {
        return cardService.update(user.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        cardService.delete(user.id(), id);
    }

    @PostMapping("/{id}/reset")
    public CardDto resetProgress(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return cardService.resetProgress(user.id(), id);
    }

    @GetMapping("/{id}/history")
    public List<ReviewHistoryDto> getHistory(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return cardService.getHistory(user.id(), id);
    }
}
