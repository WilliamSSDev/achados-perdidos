package com.academic.lostandfound.presentation.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class DateTimeParserTest {

    @Test
    void parsesTheFormatPreviouslySubmittedByTheMobileClient() {
        assertEquals(
            LocalDateTime.of(2026, 1, 24, 13, 0, 12),
            DateTimeParser.parse("2026-01-24:13:00:12")
        );
    }

    @Test
    void parsesDateAndTimeWithoutSeconds() {
        assertEquals(
            LocalDateTime.of(2026, 1, 24, 13, 0),
            DateTimeParser.parse("24/01/2026 13:00")
        );
    }

    @Test
    void acceptsAnEmptyDateForOptionalApiClients() {
        assertNull(DateTimeParser.parse(" "));
    }

    @Test
    void rejectsUnsupportedDateFormats() {
        assertThrows(IllegalArgumentException.class, () -> DateTimeParser.parse("tomorrow"));
    }
}
