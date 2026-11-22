package com.foundercrm.calendar;

import com.foundercrm.security.WorkspaceContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/calendar")
public class CalendarController {

    private final CalendarService calendar;

    public CalendarController(CalendarService calendar) {
        this.calendar = calendar;
    }

    @GetMapping("/events")
    public List<CalendarDtos.EventResponse> list(WorkspaceContext context,
                                                 @RequestParam(required = false) Instant from,
                                                 @RequestParam(required = false) Instant to) {
        return calendar.list(context, from, to);
    }

    @PostMapping("/events")
    public CalendarDtos.EventResponse create(WorkspaceContext context, @Valid @RequestBody CalendarDtos.SaveEventRequest request) {
        return calendar.create(context, request);
    }

    @GetMapping("/connection")
    public CalendarDtos.ConnectionView connection(WorkspaceContext context) {
        return calendar.connection(context);
    }

    @PostMapping("/sync")
    public CalendarDtos.SyncResponse sync(WorkspaceContext context) {
        return calendar.sync(context);
    }

    @PostMapping("/disconnect")
    public void disconnect(WorkspaceContext context) {
        calendar.disconnect(context);
    }
}
