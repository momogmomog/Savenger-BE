package com.momo.savanger.api.transaction.dto;

import com.momo.savanger.api.budget.constraints.CanAccessBudget;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.constraints.ValidAnalyticsQuery;
import com.momo.savanger.api.util.BetweenQuery;
import com.momo.savanger.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
@ValidAnalyticsQuery
public class TransactionSearchQueryForAnalytics {

    private TransactionType type;

    private BetweenQuery<BigDecimal> amount;

    private BetweenQuery<LocalDateTime> dateCreated;

    private String comment;

    private List<Long> categoryIds;

    private List<Long> userIds;

    private Long debtId;

    private Long revisionId;

    private Long recurringTransactionId;

    private Long prepaymentId;

    private Long transferTransactionId;

    private Long transferId;

    private Boolean revised;

    private Boolean noDebtTransactions;

    @NotNull
    @CanAccessBudget
    private Long budgetId;

    private List<Long> tagIds;
}
