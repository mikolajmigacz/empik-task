package com.empik.catalog.dictionary.api;

import com.empik.catalog.dictionary.api.dto.CreateDictionaryValueRequest;
import com.empik.catalog.dictionary.api.dto.DictionaryValueResponse;
import com.empik.catalog.dictionary.application.DictionaryService;
import com.empik.catalog.shared.Page;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dictionaries/{dictionaryId}/values")
public class DictionaryController {

    private final DictionaryService dictionaries;

    public DictionaryController(DictionaryService dictionaries) {
        this.dictionaries = dictionaries;
    }

    @GetMapping
    public Page<DictionaryValueResponse> search(
            @PathVariable UUID dictionaryId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return dictionaries.search(dictionaryId, q, page, size).map(DictionaryValueResponse::from);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DictionaryValueResponse create(
            @PathVariable UUID dictionaryId, @RequestBody CreateDictionaryValueRequest body) {
        return DictionaryValueResponse.from(dictionaries.create(dictionaryId, body.value()));
    }
}
