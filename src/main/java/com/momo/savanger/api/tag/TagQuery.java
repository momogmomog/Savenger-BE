package com.momo.savanger.api.tag;

import com.momo.savanger.api.budget.constraints.CanAccessBudget;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.util.BetweenQuery;
import com.momo.savanger.api.util.PageQuery;
import com.momo.savanger.api.util.SortQuery;
import com.momo.savanger.constraints.NotNull;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

@Data
public class TagQuery {

    @Valid
    @NotNull
    private PageQuery page;

    @Valid
    @NotNull
    private SortQuery sort;

    @NotNull
    @CanAccessBudget
    private Long budgetId;

    private String tagName;

    private List<Long> excludeIds;

    private BetweenQuery<BigDecimal> budgetCap;

    private Boolean active;

    private TransactionType transactionType;

    private Long categoryId;

    private Boolean includeCategorySpecific;
}
