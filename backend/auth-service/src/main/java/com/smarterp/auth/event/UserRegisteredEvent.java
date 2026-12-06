package com.smarterp.auth.event;

public record UserRegisteredEvent(Long userId, String email, String displayName) {
}