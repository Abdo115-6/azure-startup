package com.smarterp.accounting.service;

import com.smarterp.accounting.dto.AccountingEntryResponse;
import com.smarterp.accounting.dto.AccountingSummaryResponse;
import com.smarterp.accounting.dto.CreateAccountingEntryRequest;
import com.smarterp.accounting.entity.AccountingEntry;
import com.smarterp.accounting.entity.AccountingEntryType;
import com.smarterp.accounting.repository.AccountingEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AccountingEntryService {

    private final AccountingEntryRepository repository;

    public AccountingEntryResponse create(CreateAccountingEntryRequest request) {
        AccountingEntry entry = new AccountingEntry();
        entry.setType(request.type());
        entry.setDescription(request.description().trim());
        entry.setAmount(request.amount());
        entry.setCurrency(request.currency());
        entry.setPartnerId(request.partnerId());
        entry.setEntryDate(request.entryDate());
        return toResponse(repository.save(entry));
    }

    @Transactional(readOnly = true)
    public List<AccountingEntryResponse> list() {
        return repository.findAllByOrderByEntryDateDesc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AccountingSummaryResponse summary(String currency) {
        return new AccountingSummaryResponse(currency,
                repository.sumAmountByTypeAndCurrency(AccountingEntryType.PAYMENT, currency),
                repository.sumAmountByTypeAndCurrency(AccountingEntryType.EXPENSE, currency));
    }

    private AccountingEntryResponse toResponse(AccountingEntry entry) {
        return new AccountingEntryResponse(entry.getId(), entry.getType(), entry.getDescription(),
                entry.getAmount(), entry.getCurrency(), entry.getPartnerId(), entry.getEntryDate(), entry.getCreatedAt());
    }
}