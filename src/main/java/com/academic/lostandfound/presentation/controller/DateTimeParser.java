package com.academic.lostandfound.presentation.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

final class DateTimeParser {

    private static final List<DateTimeFormatter> FORMATTERS = List.of(
        DateTimeFormatter.ISO_LOCAL_DATE_TIME,
        DateTimeFormatter.ofPattern("uuuu-MM-dd:HH:mm:ss"),
        DateTimeFormatter.ofPattern("uuuu-MM-dd:HH:mm"),
        DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss"),
        DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm"),
        DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss"),
        DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
    );

    private DateTimeParser() {
    }

    static LocalDateTime parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String trimmedValue = value.trim();
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                return LocalDateTime.parse(trimmedValue, formatter.withResolverStyle(java.time.format.ResolverStyle.STRICT));
            } catch (DateTimeParseException ignored) {
                // Try the next supported user-facing format.
            }
        }

        throw new IllegalArgumentException(
            "Data inválida. Use AAAA-MM-DD HH:mm, AAAA-MM-DDTHH:mm:ss ou DD/MM/AAAA HH:mm."
        );
    }
}
