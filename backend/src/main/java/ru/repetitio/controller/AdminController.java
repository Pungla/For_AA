package ru.repetitio.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.repetitio.dto.AdminDictionarySetDto;
import ru.repetitio.dto.AdminOverviewDto;
import ru.repetitio.dto.AdminUserDto;
import ru.repetitio.dto.DictionaryDetailsDto;
import ru.repetitio.dto.DictionarySetRequest;
import ru.repetitio.dto.DictionaryWordDto;
import ru.repetitio.dto.DictionaryWordRequest;
import ru.repetitio.service.AdminService;

import java.util.List;

/**
 * Доступ только с ролью ADMIN (проверяется в SecurityConfig).
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/overview")
    public AdminOverviewDto getOverview() {
        return adminService.getOverview();
    }

    @GetMapping("/users")
    public List<AdminUserDto> getUsers() {
        return adminService.getUsers();
    }

    @GetMapping("/dictionaries")
    public List<AdminDictionarySetDto> getDictionaries() {
        return adminService.getDictionaries();
    }

    @GetMapping("/dictionaries/{id}")
    public DictionaryDetailsDto getDictionary(@PathVariable Long id) {
        return adminService.getDictionary(id);
    }

    @PostMapping("/dictionaries")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminDictionarySetDto createDictionary(@Valid @RequestBody DictionarySetRequest request) {
        return adminService.createDictionary(request);
    }

    @PutMapping("/dictionaries/{id}")
    public AdminDictionarySetDto updateDictionary(@PathVariable Long id,
                                                  @Valid @RequestBody DictionarySetRequest request) {
        return adminService.updateDictionary(id, request);
    }

    @DeleteMapping("/dictionaries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDictionary(@PathVariable Long id) {
        adminService.deleteDictionary(id);
    }

    @PostMapping("/dictionaries/{id}/words")
    @ResponseStatus(HttpStatus.CREATED)
    public DictionaryWordDto addWord(@PathVariable Long id, @Valid @RequestBody DictionaryWordRequest request) {
        return adminService.addWord(id, request);
    }

    @PutMapping("/words/{id}")
    public DictionaryWordDto updateWord(@PathVariable Long id, @Valid @RequestBody DictionaryWordRequest request) {
        return adminService.updateWord(id, request);
    }

    @DeleteMapping("/words/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWord(@PathVariable Long id) {
        adminService.deleteWord(id);
    }
}
