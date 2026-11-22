package com.foundercrm.ai;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FollowUpDateParserTest {

    @Test
    void twoWeeksIsFourteenDaysAfterTheMessage() {
        Instant sent = Instant.parse("2026-11-01T15:00:00Z");
        var hint = FollowUpDateParser.parse("Let's reconnect in two weeks.", sent).orElseThrow();
        assertEquals(sent.plus(14, ChronoUnit.DAYS), hint.dueAt());
        assertEquals(false, hint.ambiguous());
    }

    @Test
    void fuzzyCommitmentAsksForADate() {
        var hint = FollowUpDateParser.parse("Let's reconnect sometime in early December.", Instant.parse("2026-11-01T15:00:00Z"))
                .orElseThrow();
        assertTrue(hint.ambiguous());
        assertNull(hint.dueAt());
    }

    @Test
    void casualMentionWithoutACommitmentIsIgnored() {
        assertTrue(FollowUpDateParser.parse("The launch is next week.", Instant.now()).isEmpty());
    }
}
