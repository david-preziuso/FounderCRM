package com.foundercrm.calendar;

import com.fasterxml.jackson.databind.JsonNode;
import com.foundercrm.integration.GoogleHttp;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class GoogleCalendarClient implements RemoteCalendar {

    private final GoogleHttp http;

    public GoogleCalendarClient(GoogleHttp http) {
        this.http = http;
    }

    @Override
    public List<RemoteEvent> list(String accessToken, Instant start, Instant end) {
        String url = "https://www.googleapis.com/calendar/v3/calendars/primary/events?singleEvents=true&orderBy=startTime&maxResults=25"
                + "&timeMin=" + URLEncoder.encode(start.toString(), StandardCharsets.UTF_8)
                + "&timeMax=" + URLEncoder.encode(end.toString(), StandardCharsets.UTF_8);
        JsonNode response = http.get(url, accessToken);
        List<RemoteEvent> events = new ArrayList<>();
        if (!response.path("items").isArray()) {
            return events;
        }
        for (JsonNode item : response.path("items")) {
            Instant starts = parseTime(item.path("start"));
            Instant ends = parseTime(item.path("end"));
            if (starts == null || ends == null) {
                continue;
            }
            events.add(new RemoteEvent(
                    item.path("id").asText(),
                    item.path("summary").asText("(no title)"),
                    item.path("description").asText(null),
                    starts,
                    ends));
        }
        return events;
    }

    @Override
    public RemoteEvent create(String accessToken, RemoteEvent event) {
        Map<String, Object> body = Map.of(
                "summary", event.title(),
                "description", event.description() == null ? "" : event.description(),
                "start", Map.of("dateTime", event.startsAt().toString()),
                "end", Map.of("dateTime", event.endsAt().toString()));
        JsonNode created = http.postJson("https://www.googleapis.com/calendar/v3/calendars/primary/events", accessToken, body);
        return new RemoteEvent(
                created.path("id").asText(),
                created.path("summary").asText(event.title()),
                event.description(),
                event.startsAt(),
                event.endsAt());
    }

    private Instant parseTime(JsonNode node) {
        String dateTime = node.path("dateTime").asText(null);
        if (dateTime != null) {
            return Instant.parse(dateTime);
        }
        return null;
    }
}
