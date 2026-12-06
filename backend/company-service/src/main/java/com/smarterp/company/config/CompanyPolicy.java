package com.smarterp.company.config;

import java.util.Locale;

public class CompanyPolicy {

    public String normalizeTaxIdentifier(String taxIdentifier) {
        return taxIdentifier.trim().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }
}