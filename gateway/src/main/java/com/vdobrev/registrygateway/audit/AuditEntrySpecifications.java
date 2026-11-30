package com.vdobrev.registrygateway.audit;

import java.time.Instant;
import java.util.ArrayList;
import org.springframework.data.jpa.domain.Specification;

final class AuditEntrySpecifications {

    private AuditEntrySpecifications() {
    }

    static Specification<AuditEntry> matching(AuditSearch search) {
        var specifications = new ArrayList<Specification<AuditEntry>>();
        if (search.from() != null) {
            specifications.add(createdAtOrAfter(search.from()));
        }
        if (search.to() != null) {
            specifications.add(createdBefore(search.to()));
        }
        if (search.status() != null) {
            specifications.add(hasStatus(search.status()));
        }
        return Specification.allOf(specifications);
    }

    private static Specification<AuditEntry> createdAtOrAfter(Instant from) {
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.get("createdAt"), from);
    }

    private static Specification<AuditEntry> createdBefore(Instant to) {
        return (root, query, builder) -> builder.lessThan(root.get("createdAt"), to);
    }

    private static Specification<AuditEntry> hasStatus(AuditStatus status) {
        return (root, query, builder) -> builder.equal(root.get("status"), status);
    }
}
