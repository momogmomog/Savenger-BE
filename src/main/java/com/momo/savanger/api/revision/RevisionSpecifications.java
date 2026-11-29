package com.momo.savanger.api.revision;

import com.momo.savanger.api.util.BetweenQuery;
import com.momo.savanger.api.util.QuerySpecifications;
import com.momo.savanger.api.util.ReflectionUtils;
import com.momo.savanger.api.util.SortQuery;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RevisionSpecifications {

    public static Specification<Revision> idEquals(final Long id) {
        return QuerySpecifications.equal(Revision_.id, id);
    }

    public static Specification<Revision> budgetIdEquals(final Long budgetId) {
        return QuerySpecifications.equalIfPresent(Revision_.budgetId, budgetId);
    }

    public static Specification<Revision> betweenRevisionDate(
            final BetweenQuery<LocalDateTime> query) {
        return QuerySpecifications.between(Revision_.revisionDate, query);
    }

    public static Specification<Revision> betweenBudgetStartDate(
            final BetweenQuery<LocalDateTime> query) {
        return QuerySpecifications.between(Revision_.budgetStartDate, query);
    }

    public static Specification<Revision> isAutoRevise(final Boolean autoRevise) {
        return QuerySpecifications.equalIfPresent(Revision_.autoRevise, autoRevise);
    }

    public static Specification<Revision> maybeContainsComment(final String comment) {
        return QuerySpecifications.containsIfPresent(Revision_.comment, comment);
    }

    public static Specification<Revision> sort(SortQuery sortQuery) {
        if (!ReflectionUtils.fieldExists(Revision.class, sortQuery.getField())) {
            sortQuery.setField(Revision_.ID);
        }

        return (root, query, criteriaBuilder)
                -> QuerySpecifications.sort(
                        Revision.class,
                        root.get(sortQuery.getField()),
                        sortQuery.getDirection()
                )
                .toPredicate(root, query, criteriaBuilder);
    }
}
