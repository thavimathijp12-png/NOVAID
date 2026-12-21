package com.novaid.repository;

import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class DigitalItemSpecifications {

    private DigitalItemSpecifications() {
    }

    public static Specification<DigitalItem> ownedByWithFilters(
            Long ownerId,
            String search,
            ItemCategory category,
            ItemStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("owner").get("id"), ownerId));

            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (search != null && !search.isBlank()) {
                String pattern = toEscapedLikePattern(search);
                Predicate byName = cb.like(cb.lower(root.get("name")), pattern, '\\');
                Predicate byBrand = cb.like(cb.lower(root.get("brand")), pattern, '\\');
                Predicate byModel = cb.like(cb.lower(root.get("model")), pattern, '\\');
                Predicate byCode = cb.like(cb.lower(root.get("uniqueItemCode")), pattern, '\\');
                predicates.add(cb.or(byName, byBrand, byModel, byCode));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<DigitalItem> adminWithFilters(
            String search, ItemCategory category, ItemStatus status) {
        return (root, query, cb) -> {
            if (query != null && Long.class != query.getResultType() && long.class != query.getResultType()) {
                root.fetch("owner", JoinType.INNER);
            }
            List<Predicate> predicates = new ArrayList<>();
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (search != null && !search.isBlank()) {
                String pattern = toEscapedLikePattern(search);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern, '\\'),
                        cb.like(cb.lower(root.get("uniqueItemCode")), pattern, '\\'),
                        cb.like(cb.lower(root.get("owner").get("email")), pattern, '\\'),
                        cb.like(cb.lower(root.get("owner").get("fullName")), pattern, '\\')
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static String toEscapedLikePattern(String search) {
        String escaped = search.trim()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
