package com.foundercrm.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignalDetectorTest {

    @Test
    void pricingLanguageIsRecognizedWhenADemoIsAlsoMentioned() {
        var signal = SignalDetector.detect("Sounds good. Can we schedule a demo next Thursday? Send pricing after.");
        assertTrue(signal.isPresent());
        assertEquals("Proposal", signal.get().stageName());
    }

    @Test
    void requestIsFollowUpOnly() {
        String request = "Can we schedule a demo next Thursday?";
        assertTrue(SignalDetector.requestsMeeting(request));
        assertTrue(SignalDetector.detect(request).isEmpty());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {
            "Please don't send pricing yet.", "We decided not to delay. Let's proceed.",
            "No legal review is necessary.", "A demo is confirmed?", "Our demo was cancelled.",
            "If the demo is confirmed, let me know.", "Thanks!\n> Send pricing",
            "Thanks!\nOn Monday Sam wrote:\nPlease send pricing", "We don’t need a proposal."
    })
    void ambiguousOrQuotedTextDoesNotAdvanceADeal(String text) {
        assertTrue(SignalDetector.detect(text).isEmpty());
    }

    @Test
    void confirmedDemoMapsToMeetingScheduled() {
        var signal = SignalDetector.detect("Our demo is confirmed for next Thursday.");
        assertEquals("Meeting Scheduled", signal.get().stageName());
    }

    @Test
    void lostLanguageWinsOverInterest() {
        var signal = SignalDetector.detect("We're interested, but we decided not to move forward.");
        assertEquals("Closed Lost", signal.get().stageName());
    }

    @Test
    void emptyTextIsNotASignal() {
        assertTrue(SignalDetector.detect("   ").isEmpty());
    }
}
