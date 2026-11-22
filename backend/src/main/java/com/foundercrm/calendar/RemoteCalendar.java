package com.foundercrm.calendar;

import java.time.Instant;
import java.util.List;

public interface RemoteCalendar {

    List<RemoteEvent> list(String accessToken, Instant start, Instant end);

    RemoteEvent create(String accessToken, RemoteEvent event);

    record RemoteEvent(String providerEventId, String title, String description, Instant startsAt, Instant endsAt) {
    }
}
