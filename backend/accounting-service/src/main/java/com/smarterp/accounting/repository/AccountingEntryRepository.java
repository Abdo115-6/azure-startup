package com.smarterp.accounting.repository;

import com.smarterp.accounting.entity.AccountingEntry;
import com.smarterp.accounting.entity.AccountingEntryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface AccountingEntryRepository extends JpaRepository<AccountingEntry, Long> {

    List<AccountingEntry> findAllByOrderByEntryDateDesc();

    @Query("select coalesce(sum(entry.amount), 0) from AccountingEntry entry where entry.type = :type and entry.currency = :currency")
    BigDecimal sumAmountByTypeAndCurrency(
            @Param("type") AccountingEntryType type,
            @Param("currency") String currency);
}