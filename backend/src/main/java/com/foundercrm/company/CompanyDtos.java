package com.foundercrm.company;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class CompanyDtos {

    private CompanyDtos() {
    }

    public record CompanyResponse(
            UUID id,
            String name,
            String industry,
            String website,
            String location,
            String notes,
            Instant createdAt
    ) {
    }

    public record SaveCompanyRequest(
            @NotBlank @Size(max = 255) String name,
            @Size(max = 255) String industry,
            @Size(max = 255) String website,
            @Size(max = 255) String location,
            @Size(max = 5000) String notes
    ) {
    }
}
