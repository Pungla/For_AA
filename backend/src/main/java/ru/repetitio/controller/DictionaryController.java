package ru.repetitio.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.DictionaryDetailsDto;
import ru.repetitio.dto.DictionarySetDto;
import ru.repetitio.dto.ImportResultDto;
import ru.repetitio.security.AuthUser;
import ru.repetitio.service.DictionaryService;

import java.util.List;

@RestController
@RequestMapping("/api/dictionaries")
@RequiredArgsConstructor
public class DictionaryController {

    private final DictionaryService dictionaryService;

    @GetMapping
    public List<DictionarySetDto> getSets(@AuthenticationPrincipal AuthUser user) {
        return dictionaryService.getSets(user.id());
    }

    @GetMapping("/{id}")
    public DictionaryDetailsDto getSet(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return dictionaryService.getSet(user.id(), id);
    }

    @PostMapping("/{id}/import")
    public ImportResultDto importSet(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return dictionaryService.importSet(user.id(), id);
    }
}
