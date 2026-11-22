package com.foundercrm.prospect;

import com.foundercrm.domain.RelationshipStatus;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.UUID;

public final class ProspectSpecifications {

    private ProspectSpecifications() {
    }

    public static Specification<ProspectEntity> workspace(UUID workspaceId) {
        return (root, query, cb) -> cb.equal(root.get("workspaceId"), workspaceId);
    }

    public static Specification<ProspectEntity> notArchived() {
        return (root, query, cb) -> cb.isFalse(root.get("archived"));
    }

    public static Specification<ProspectEntity> status(RelationshipStatus status) {
        return (root, query, cb) -> cb.equal(root.get("relationshipStatus"), status);
    }

    public static Specification<ProspectEntity> company(UUID companyId) {
        return (root, query, cb) -> cb.equal(root.get("company").get("id"), companyId);
    }

    public static Specification<ProspectEntity> owner(UUID ownerId) {
        return (root, query, cb) -> cb.equal(root.get("ownerId"), ownerId);
    }

    public static Specification<ProspectEntity> tag(String tag) {
        return (root, query, cb) -> cb.isMember(tag, root.get("tags"));
    }

    public static Specification<ProspectEntity> search(String term) {
        String like = "%" + term.toLowerCase() + "%";
        return (root, query, cb) -> {
            var company = root.join("company", JoinType.LEFT);
            return cb.or(
                    cb.like(cb.lower(root.get("firstName")), like),
                    cb.like(cb.lower(root.get("lastName")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("email"), "")), like),
                    cb.like(cb.lower(cb.coalesce(root.get("jobTitle"), "")), like),
                    cb.like(cb.lower(cb.coalesce(company.get("name"), "")), like)
            );
        };
    }

    public static Specification<ProspectEntity> orderByRecentActivity() {
        return (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                var activity = cb.coalesce(root.get("lastActivityAt"), Instant.EPOCH);
                query.orderBy(cb.desc(activity), cb.asc(root.get("lastName")), cb.asc(root.get("firstName")));
            }
            return cb.conjunction();
        };
    }

    public static Specification<ProspectEntity> orderByName() {
        return (root, query, cb) -> {
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                query.orderBy(cb.asc(root.get("lastName")), cb.asc(root.get("firstName")));
            }
            return cb.conjunction();
        };
    }
}
