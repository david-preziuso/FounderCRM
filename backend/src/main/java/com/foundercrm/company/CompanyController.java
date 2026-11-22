package com.foundercrm.company;

import com.foundercrm.security.WorkspaceContext;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyService companies;

    public CompanyController(CompanyService companies) {
        this.companies = companies;
    }

    @GetMapping
    public List<CompanyDtos.CompanyResponse> list(WorkspaceContext context) {
        return companies.list(context);
    }

    @GetMapping("/{id}")
    public CompanyDtos.CompanyResponse get(WorkspaceContext context, @PathVariable UUID id) {
        return companies.get(context, id);
    }

    @PostMapping
    public CompanyDtos.CompanyResponse create(WorkspaceContext context, @Valid @RequestBody CompanyDtos.SaveCompanyRequest request) {
        return companies.create(context, request);
    }

    @PutMapping("/{id}")
    public CompanyDtos.CompanyResponse update(WorkspaceContext context, @PathVariable UUID id,
                                              @Valid @RequestBody CompanyDtos.SaveCompanyRequest request) {
        return companies.update(context, id, request);
    }
}
