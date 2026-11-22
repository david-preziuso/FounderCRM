package com.foundercrm.search;

import com.foundercrm.company.CompanyRepository;
import com.foundercrm.opportunity.OpportunityRepository;
import com.foundercrm.prospect.ProspectEntity;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.prospect.ProspectSpecifications;
import com.foundercrm.security.WorkspaceContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final ProspectRepository prospects;
    private final CompanyRepository companies;
    private final OpportunityRepository opportunities;

    public SearchController(ProspectRepository prospects, CompanyRepository companies, OpportunityRepository opportunities) {
        this.prospects = prospects;
        this.companies = companies;
        this.opportunities = opportunities;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public SearchResponse search(WorkspaceContext context, @RequestParam(defaultValue = "") String q) {
        String term = q.trim();
        if (term.length() < 2) {
            return new SearchResponse(List.of(), List.of(), List.of());
        }
        String needle = term.toLowerCase(Locale.ROOT);
        Specification<ProspectEntity> spec = ProspectSpecifications.workspace(context.workspaceId())
                .and(ProspectSpecifications.notArchived())
                .and(ProspectSpecifications.search(term));
        List<Hit> people = prospects.findAll(spec, PageRequest.of(0, 6)).stream()
                .map(prospect -> new Hit("PROSPECT", prospect.getId(), prospect.displayName(),
                        prospect.getCompany() == null ? prospect.getEmail() : prospect.getCompany().getName()))
                .toList();
        List<Hit> orgs = companies.findByWorkspaceIdOrderByNameAsc(context.workspaceId()).stream()
                .filter(company -> company.getName().toLowerCase(Locale.ROOT).contains(needle))
                .limit(6)
                .map(company -> new Hit("COMPANY", company.getId(), company.getName(), company.getIndustry()))
                .toList();
        List<Hit> deals = opportunities.findBoard(context.workspaceId()).stream()
                .filter(opportunity -> opportunity.getName().toLowerCase(Locale.ROOT).contains(needle)
                        || (opportunity.getCompany() != null && opportunity.getCompany().getName().toLowerCase(Locale.ROOT).contains(needle)))
                .limit(6)
                .map(opportunity -> new Hit("OPPORTUNITY", opportunity.getId(), opportunity.getName(),
                        opportunity.getCompany() == null ? opportunity.getStage().getName() : opportunity.getCompany().getName()))
                .toList();
        return new SearchResponse(people, orgs, deals);
    }

    public record SearchResponse(List<Hit> prospects, List<Hit> companies, List<Hit> opportunities) {
    }

    public record Hit(String type, UUID id, String title, String subtitle) {
    }
}
