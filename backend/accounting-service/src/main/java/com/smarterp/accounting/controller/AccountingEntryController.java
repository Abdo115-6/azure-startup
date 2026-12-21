package com.smarterp.accounting.controller;

import com.smarterp.accounting.dto.AccountingEntryResponse;
import com.smarterp.accounting.dto.AccountingSummaryResponse;
import com.smarterp.accounting.dto.CreateAccountingEntryRequest;
import com.smarterp.accounting.service.AccountingEntryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/api/accounting")
@RequiredArgsConstructor
public class AccountingEntryController {

    private final AccountingEntryService service;

    @GetMapping("/entries")
    public List<AccountingEntryResponse> listEntries() {
        return service.list();
    }

    @PostMapping("/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountingEntryResponse createEntry(@Valid @RequestBody CreateAccountingEntryRequest request) {
        return service.create(request);
    }

    @GetMapping("/summary")
    public AccountingSummaryResponse getSummary(
            @RequestParam(defaultValue = "USD") @Pattern(regexp = "[A-Z]{3}") String currency) {
        return service.summary(currency);
    }
}