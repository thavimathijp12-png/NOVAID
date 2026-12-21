package com.novaid.repository;

import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class RecoveryRequestSpecifications {

    private RecoveryRequestSpecifications() {
    }

    public static Specification<RecoveryRequest> ownedByWithFilters(
            Long ownerId, Long itemId, RecoveryStatus status) {
        return (root, query, cb) -> {
            if (query != null && Long.class != query.getResultType() && long.class != query.getResultType()) {
                root.fetch("item", JoinType.INNER);
            }
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("owner").get("id"), ownerId));

            if (itemId != null) {
                predicates.add(cb.equal(root.get("item").get("id"), itemId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<RecoveryRequest> adminWithFilters(
            RecoveryStatus status, String search) {
        return (root, query, cb) -> {
            if (query != null && Long.class != query.getResultType() && long.class != query.getResultType()) {
                root.fetch("item", JoinType.INNER);
                root.fetch("owner", JoinType.INNER);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (search != null && !search.isBlank()) {
                String escaped = search.trim()
                        .toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\")
                        .replace("%", "\\%")
                        .replace("_", "\\_");
                String pattern = "%" + escaped + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("item").get("name")), pattern, '\\'),
                        cb.like(cb.lower(root.get("item").get("uniqueItemCode")), pattern, '\\'),
                        cb.like(cb.lower(root.get("finderName")), pattern, '\\'),
                        cb.like(cb.lower(root.get("finderEmail")), pattern, '\\'),
                        cb.like(cb.lower(root.get("owner").get("email")), pattern, '\\')
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
