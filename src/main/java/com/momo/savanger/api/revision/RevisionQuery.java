package com.momo.savanger.api.revision;

import com.momo.savanger.api.budget.constraints.CanAccessBudget;
import com.momo.savanger.api.util.BetweenQuery;
import com.momo.savanger.api.util.PageQuery;
import com.momo.savanger.api.util.SortQuery;
import com.momo.savanger.constraints.NotNull;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class RevisionQuery {

    @Valid
    @NotNull
    private PageQuery page;

    @Valid
    @NotNull
    private SortQuery sort;

    @NotNull
    @CanAccessBudget
    private Long budgetId;

    private BetweenQuery<LocalDateTime> revisionDate;

    private BetweenQuery<LocalDateTime> budgetStartDate;

    private Boolean autoRevise;

    private String comment;
}
