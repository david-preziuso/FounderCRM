package com.foundercrm.ai;

import com.foundercrm.domain.ClosedState;
import com.foundercrm.opportunity.OpportunityEntity;
import com.foundercrm.opportunity.PipelineStageEntity;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DealMatcherTest {
    private OpportunityEntity deal(String name, long value, ClosedState state) {
        var stage = new PipelineStageEntity();
        stage.setClosedState(state);
        var deal = new OpportunityEntity();
        deal.setStage(stage);
        deal.setName(name);
        deal.setValueCents(value);
        return deal;
    }

    @Test
    void oneUnambiguousMatchBeatsDealSize() {
        var small = deal("Pilot", 100, ClosedState.OPEN);
        var large = deal("Full rollout", 50000, ClosedState.OPEN);
        var deals = List.of(small, large);
        assertSame(small, DealMatcher.match(deals, "Re: PILOT", "Send pricing").orElseThrow());
        assertSame(small, DealMatcher.match(deals, "", "Pricing for Pilot?").orElseThrow());
        assertTrue(DealMatcher.match(deals, "CoPilot", "Send pricing").isEmpty());
        assertTrue(DealMatcher.match(deals, "Pilot", "Full rollout quote").isEmpty());
        assertTrue(DealMatcher.match(deals, "Re: Quote", "Send pricing\n> Full rollout").isEmpty());
    }

    @Test
    void closedDealsAreExcluded() {
        var active = deal("Pilot", 100, ClosedState.OPEN);
        var closed = deal("Full rollout", 50000, ClosedState.LOST);
        assertSame(active, DealMatcher.match(List.of(active, closed), "", "Pricing?").orElseThrow());
        assertTrue(DealMatcher.match(List.of(closed), "", "Pricing?").isEmpty());
    }
}
