package com.foundercrm.prospect;

import com.foundercrm.common.PageResponse;
import com.foundercrm.security.WorkspaceContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/prospects")
public class ProspectController {

    private final ProspectService prospects;

    public ProspectController(ProspectService prospects) {
        this.prospects = prospects;
    }

    @GetMapping
    public PageResponse<ProspectDtos.ProspectResponse> list(
            WorkspaceContext context,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) UUID ownerId,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "activity") String sort,
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return prospects.list(context, q, status, companyId, ownerId, tag, sort, includeArchived, page, size);
    }

    @GetMapping("/duplicates")
    public List<ProspectDtos.DuplicateGroup> duplicates(WorkspaceContext context) {
        return prospects.duplicates(context);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProspectDtos.ProspectResponse create(WorkspaceContext context, @Valid @RequestBody ProspectDtos.SaveProspectRequest request) {
        return prospects.create(context, request);
    }

    @PostMapping(value = "/import", consumes = "multipart/form-data")
    public ProspectDtos.ImportResult importCsv(WorkspaceContext context, @RequestParam("file") MultipartFile file) {
        return prospects.importCsv(context, file);
    }

    @GetMapping("/{id}")
    public ProspectDtos.ProspectDetail detail(WorkspaceContext context, @PathVariable UUID id) {
        return prospects.detail(context, id);
    }

    @GetMapping("/{id}/timeline")
    public List<ProspectDtos.TimelineItem> timeline(WorkspaceContext context, @PathVariable UUID id) {
        return prospects.timeline(context, id);
    }

    @PutMapping("/{id}")
    public ProspectDtos.ProspectResponse update(WorkspaceContext context, @PathVariable UUID id,
                                                @Valid @RequestBody ProspectDtos.SaveProspectRequest request) {
        return prospects.update(context, id, request);
    }

    @PostMapping("/{id}/archive")
    public ProspectDtos.ProspectResponse archive(WorkspaceContext context, @PathVariable UUID id) {
        return prospects.archive(context, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(WorkspaceContext context, @PathVariable UUID id) {
        prospects.delete(context, id);
    }

    @PostMapping("/{id}/notes")
    public ProspectDtos.TimelineItem addNote(WorkspaceContext context, @PathVariable UUID id,
                                             @Valid @RequestBody ProspectDtos.NoteRequest request) {
        return prospects.addNote(context, id, request.body());
    }
}
