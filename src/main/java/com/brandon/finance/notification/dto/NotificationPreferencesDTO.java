package com.brandon.finance.notification.dto;

import jakarta.validation.constraints.NotNull;

public record NotificationPreferencesDTO(@NotNull Boolean budgetAlertsEnabled) {}
