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
    void demoRequestMapsToMeetingScheduled() {
        var signal = SignalDetector.detect("Sounds good. Can we schedule a demo next Thursday?");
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
