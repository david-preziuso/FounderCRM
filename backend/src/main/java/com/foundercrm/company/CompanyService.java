package com.foundercrm.company;

import com.foundercrm.common.ApiException;
import com.foundercrm.common.Text;
import com.foundercrm.security.WorkspaceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CompanyService {

    private final CompanyRepository companies;

    public CompanyService(CompanyRepository companies) {
        this.companies = companies;
    }

    @Transactional(readOnly = true)
    public List<CompanyDtos.CompanyResponse> list(WorkspaceContext context) {
        return companies.findByWorkspaceIdOrderByNameAsc(context.workspaceId()).stream()
                .map(CompanyService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CompanyDtos.CompanyResponse get(WorkspaceContext context, UUID id) {
        return toResponse(require(context.workspaceId(), id));
    }

    @Transactional
    public CompanyDtos.CompanyResponse create(WorkspaceContext context, CompanyDtos.SaveCompanyRequest request) {
        CompanyEntity company = new CompanyEntity();
        company.setWorkspaceId(context.workspaceId());
        apply(company, request);
        return toResponse(companies.save(company));
    }

    @Transactional
    public CompanyDtos.CompanyResponse update(WorkspaceContext context, UUID id, CompanyDtos.SaveCompanyRequest request) {
        CompanyEntity company = require(context.workspaceId(), id);
        apply(company, request);
        return toResponse(company);
    }

    @Transactional
    public CompanyEntity findOrCreate(UUID workspaceId, String name, String industry, String website, String location) {
        String cleaned = Text.blankToNull(name);
        if (cleaned == null) {
            return null;
        }
        return companies.findByWorkspaceIdAndNameIgnoreCase(workspaceId, cleaned)
                .orElseGet(() -> {
                    CompanyEntity company = new CompanyEntity();
                    company.setWorkspaceId(workspaceId);
                    company.setName(cleaned);
                    company.setIndustry(Text.blankToNull(industry));
                    company.setWebsite(Text.blankToNull(website));
                    company.setLocation(Text.blankToNull(location));
                    return companies.save(company);
                });
    }

    private CompanyEntity require(UUID workspaceId, UUID id) {
        return companies.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> ApiException.notFound("Company not found."));
    }

    private static void apply(CompanyEntity company, CompanyDtos.SaveCompanyRequest request) {
        company.setName(request.name().trim());
        company.setIndustry(Text.blankToNull(request.industry()));
        company.setWebsite(Text.blankToNull(request.website()));
        company.setLocation(Text.blankToNull(request.location()));
        company.setNotes(Text.blankToNull(request.notes()));
    }

    static CompanyDtos.CompanyResponse toResponse(CompanyEntity company) {
        return new CompanyDtos.CompanyResponse(
                company.getId(),
                company.getName(),
                company.getIndustry(),
                company.getWebsite(),
                company.getLocation(),
                company.getNotes(),
                company.getCreatedAt());
    }
}
