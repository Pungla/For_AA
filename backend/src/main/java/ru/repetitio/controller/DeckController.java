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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.DeckDto;
import ru.repetitio.dto.DeckRequest;
import ru.repetitio.security.AuthUser;
import ru.repetitio.service.DeckService;

import java.util.List;

@RestController
@RequestMapping("/api/decks")
@RequiredArgsConstructor
public class DeckController {

    private final DeckService deckService;

    @GetMapping
    public List<DeckDto> getDecks(@AuthenticationPrincipal AuthUser user) {
        return deckService.getDecks(user.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeckDto create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody DeckRequest request) {
        return deckService.create(user.id(), request);
    }

    @PutMapping("/{id}")
    public DeckDto update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                          @Valid @RequestBody DeckRequest request) {
        return deckService.update(user.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                       @RequestParam(defaultValue = "false") boolean withCards) {
        deckService.delete(user.id(), id, withCards);
    }
}
