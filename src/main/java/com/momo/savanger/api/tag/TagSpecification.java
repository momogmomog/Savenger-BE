package com.momo.savanger.api.tag;

import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.Category_;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.util.BetweenQuery;
import com.momo.savanger.api.util.QuerySpecifications;
import com.momo.savanger.api.util.ReflectionUtils;
import com.momo.savanger.api.util.SortQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.CollectionUtils;

public final class TagSpecification {

    public static Specification<Tag> idEquals(final Long id) {
        return QuerySpecifications.equal(Tag_.id, id);
    }

    public static Specification<Tag> idIn(final List<Long> ids) {
        return (root, query, criteriaBuilder) -> root.get(Tag_.id).in(ids);
    }

    public static Specification<Tag> budgetIdEquals(final Long budgetId) {
        return QuerySpecifications.equal(Tag_.budgetId, budgetId);
    }

    public static Specification<Tag> nameContains(final String name) {
        return QuerySpecifications.containsIfPresent(Tag_.tagName, name);
    }

    public static Specification<Tag> capBetween(final BetweenQuery<BigDecimal> betweenQuery) {
        return QuerySpecifications.between(Tag_.budgetCap, betweenQuery);
    }

    public static Specification<Tag> activeEquals(final Boolean active) {
        return QuerySpecifications.equalIfPresent(Tag_.active, active);
    }

    public static Specification<Tag> compatibleWithTransactionType(
            final TransactionType transactionType) {
        if (transactionType == null) {
            return Specification.where(null);
        }

        return (root, query, cb) -> cb.or(
                cb.isNull(root.get(Tag_.transactionType)),
                cb.equal(root.get(Tag_.transactionType), transactionType)
        );
    }

    public static Specification<Tag> compatibleWithCategory(
            final Long categoryId,
            final Boolean includeCategorySpecific) {
        if (categoryId == null && !Boolean.FALSE.equals(includeCategorySpecific)) {
            return Specification.where(null);
        }

        return (root, query, cb) -> {
            final Join<Tag, Category> join = root.join(Tag_.categories, JoinType.LEFT);
            if (categoryId == null) {
                return cb.isNull(join.get(Category_.id));
            }
            return cb.or(
                    cb.isNull(join.get(Category_.id)),
                    cb.equal(join.get(Category_.id), categoryId)
            );
        };
    }

    public static Specification<Tag> idNotIn(final List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return Specification.where(null);
        }

        return (root, query, cb) -> cb.not(root.get(Tag_.id).in(ids));
    }

    public static Specification<Tag> sort(SortQuery sortQuery) {
        if (!ReflectionUtils.fieldExists(Tag.class, sortQuery.getField())) {
            sortQuery.setField(Tag_.ID);
        }

        return (root, query, criteriaBuilder)
                -> QuerySpecifications.sort(
                        Tag.class,
                        root.get(sortQuery.getField()),
                        sortQuery.getDirection()
                )
                .toPredicate(root, query, criteriaBuilder);
    }
}
