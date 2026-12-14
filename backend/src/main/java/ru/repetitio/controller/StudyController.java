package ru.repetitio.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.CardDto;
import ru.repetitio.dto.ReviewRequest;
import ru.repetitio.dto.StudyQueueDto;
import ru.repetitio.dto.SummaryDto;
import ru.repetitio.dto.SyncRequest;
import ru.repetitio.dto.SyncResultDto;
import ru.repetitio.security.AuthUser;
import ru.repetitio.service.StudyService;

@RestController
@RequestMapping("/api/study")
@RequiredArgsConstructor
public class StudyController {

    private final StudyService studyService;

    @GetMapping("/queue")
    public StudyQueueDto getQueue(@AuthenticationPrincipal AuthUser user,
                                  @RequestParam(required = false) Long deckId) {
        return studyService.getQueue(user.id(), deckId);
    }

    @GetMapping("/summary")
    public SummaryDto getSummary(@AuthenticationPrincipal AuthUser user) {
        return studyService.getSummary(user.id());
    }

    @PostMapping("/review")
    public CardDto review(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ReviewRequest request) {
        return studyService.review(user.id(), request);
    }

    @PostMapping("/sync")
    public SyncResultDto sync(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody SyncRequest request) {
        return studyService.sync(user.id(), request.reviews());
    }
}
