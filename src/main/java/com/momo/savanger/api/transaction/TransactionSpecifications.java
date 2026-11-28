package com.momo.savanger.api.transaction;

import static com.momo.savanger.api.util.QuerySpecificationUtils.getOrCreateJoin;

import com.momo.savanger.api.tag.Tag;
import com.momo.savanger.api.tag.Tag_;
import com.momo.savanger.api.transfer.transferTransaction.TransferTransaction_;
import com.momo.savanger.api.util.BetweenQuery;
import com.momo.savanger.api.util.BooleanUtils;
import com.momo.savanger.api.util.QuerySpecifications;
import com.momo.savanger.api.util.ReflectionUtils;
import com.momo.savanger.api.util.SortQuery;
import jakarta.persistence.criteria.Join;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.CollectionUtils;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TransactionSpecifications {

    public static Specification<Transaction> idEquals(final Long id) {
        return QuerySpecifications.equal(Transaction_.id, id);
    }

    public static Specification<Transaction> budgetIdEquals(final Long budgetId) {
        return QuerySpecifications.equal(Transaction_.budgetId, budgetId);
    }

    public static Specification<Transaction> noTransferTransaction() {
        return (root, query, criteriaBuilder) -> root.get(Transaction_.transferTransactionId)
                .isNull();
    }

    public static Specification<Transaction> transferTransactionIdEquals(
            final Long transferTransactionId) {
        return QuerySpecifications.equalIfPresent(
                Transaction_.transferTransactionId,
                transferTransactionId
        );
    }

    public static Specification<Transaction> transferIdEquals(final Long transferId) {
        return QuerySpecifications.equalJoinIfPresent(
                Transaction_.transferTransaction,
                TransferTransaction_.transferId,
                transferId
        );
    }

    public static Specification<Transaction> betweenAmount(final BetweenQuery<BigDecimal> query) {
        return QuerySpecifications.between(Transaction_.amount, query);
    }

    public static Specification<Transaction> maybeContainsComment(final String comment) {
        return QuerySpecifications.containsIfPresent(Transaction_.comment, comment);
    }

    public static Specification<Transaction> maybeRevised(final Boolean revised) {

        if (revised == null) {
            return (((root, query, criteriaBuilder) -> criteriaBuilder.conjunction()));
        }

        if (revised) {
            return revisionIsNotNull();
        } else {
            return revisionIsNull();
        }
    }

    public static Specification<Transaction> revisionIsNull() {
        return ((root, query, criteriaBuilder) -> root.get(Transaction_.revisionId).isNull());
    }

    public static Specification<Transaction> revisionIsNotNull() {
        return ((root, query, criteriaBuilder) -> root.get(Transaction_.revisionId).isNotNull());
    }

    public static Specification<Transaction> revisionIdEquals(final Long revisionId) {
        return QuerySpecifications.equalIfPresent(Transaction_.revisionId, revisionId);
    }

    public static Specification<Transaction> recurringTransactionIdEquals(
            final Long recurringTransactionId) {
        return QuerySpecifications.equalIfPresent(
                Transaction_.recurringTransactionId,
                recurringTransactionId
        );
    }

    public static Specification<Transaction> categoryIdEquals(final Long categoryId) {
        return QuerySpecifications.equalIfPresent(Transaction_.categoryId, categoryId);
    }

    public static Specification<Transaction> categoryIdContains(
            final Collection<Long> categoryIds) {
        return QuerySpecifications.inIfPresent(Transaction_.categoryId, categoryIds);
    }

    public static Specification<Transaction> typeEquals(final TransactionType type) {
        return QuerySpecifications.equalIfPresent(Transaction_.type, type);
    }

    public static Specification<Transaction> betweenDate(final BetweenQuery<LocalDateTime> query) {
        return QuerySpecifications.between(Transaction_.dateCreated, query);
    }

    public static Specification<Transaction> userIdEquals(final Long userId) {
        return QuerySpecifications.equalIfPresent(Transaction_.userId, userId);
    }

    public static Specification<Transaction> userIdContains(
            final Collection<Long> userIds) {
        return QuerySpecifications.inIfPresent(Transaction_.userId, userIds);
    }

    public static Specification<Transaction> noDebtTransactions(Boolean noDebtTransactions) {
        if (BooleanUtils.isTrue(noDebtTransactions)) {
            return (root, query, criteriaBuilder) -> root.get(Transaction_.debtId).isNull();
        }

        return Specification.where(null);
    }

    public static Specification<Transaction> noPrepaymentTransaction() {
        return (root, query, criteriaBuilder) -> root.get(Transaction_.prepaymentId).isNull();
    }

    public static Specification<Transaction> prepaymentIdEquals(
            final Long prepaymentId) {
        return QuerySpecifications.equalIfPresent(
                Transaction_.prepaymentId,
                prepaymentId
        );
    }

    public static Specification<Transaction> debtIdEquals(Long debtId) {
        return QuerySpecifications.equalIfPresent(Transaction_.debtId, debtId);
    }

    public static Specification<Transaction> isLinkedToTag(final Long tagId) {
        if (tagId == null) {
            return Specification.where(null);
        }

        return (root, query, criteriaBuilder) -> {
            final Join<Transaction, Tag> join = getOrCreateJoin(root, Transaction_.tags);
            return criteriaBuilder.equal(join.get(Tag_.id), tagId);
        };
    }

    public static Specification<Transaction> tagsContain(final Collection<Long> tagIds) {
        if (CollectionUtils.isEmpty(tagIds)) {
            return Specification.where(null);
        }

        return (root, query, criteriaBuilder) -> {
            final Join<Transaction, Tag> join = getOrCreateJoin(root, Transaction_.tags);
            return join.get(Tag_.id).in(tagIds);
        };
    }

    public static Specification<Transaction> sort(SortQuery sortQuery) {
        if (!ReflectionUtils.fieldExists(Transaction.class, sortQuery.getField())) {
            sortQuery.setField(Transaction_.ID);
        }

        return (root, query, criteriaBuilder)
                -> QuerySpecifications.sort(
                        Transaction.class,
                        root.get(sortQuery.getField()),
                        sortQuery.getDirection()
                )
                .toPredicate(root, query, criteriaBuilder);
    }

}
