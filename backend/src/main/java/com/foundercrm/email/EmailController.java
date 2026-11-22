package com.foundercrm.email;

import com.foundercrm.security.WorkspaceContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    private final EmailService emails;

    public EmailController(EmailService emails) {
        this.emails = emails;
    }

    @GetMapping("/threads")
    public List<EmailDtos.ThreadSummary> list(WorkspaceContext context) {
        return emails.list(context);
    }

    @GetMapping("/threads/{id}")
    public EmailDtos.ThreadDetail detail(WorkspaceContext context, @PathVariable UUID id) {
        return emails.detail(context, id);
    }

    @GetMapping("/connection")
    public EmailDtos.ConnectionView connection(WorkspaceContext context) {
        return emails.connection(context);
    }

    @PostMapping("/sync")
    public EmailDtos.SyncResponse sync(WorkspaceContext context) {
        return emails.sync(context);
    }

    @PostMapping("/disconnect")
    public void disconnect(WorkspaceContext context) {
        emails.disconnect(context);
    }

    @PostMapping("/draft")
    public EmailDtos.DraftResponse draft(WorkspaceContext context, @Valid @RequestBody EmailDtos.DraftRequest request) {
        return emails.draft(context, request.prospectId(), request.instruction());
    }

    @PostMapping("/send")
    public EmailDtos.SendResponse send(WorkspaceContext context, @Valid @RequestBody EmailDtos.SendRequest request) {
        return emails.send(context, request);
    }

    @PostMapping("/drafts")
    public EmailDtos.SendResponse keepDraft(WorkspaceContext context, @Valid @RequestBody EmailDtos.SendRequest request) {
        return emails.keepDraft(context, request);
    }
}
