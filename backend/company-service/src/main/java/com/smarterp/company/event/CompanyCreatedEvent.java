package com.smarterp.company.event;

public record CompanyCreatedEvent(Long companyId, String name, String taxIdentifier) {
}