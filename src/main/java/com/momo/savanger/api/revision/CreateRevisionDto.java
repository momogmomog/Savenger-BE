package com.momo.savanger.api.revision;

import com.momo.savanger.api.budget.constraints.CanAccessBudget;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.revision.constraints.ValidRevisionBalance;
import com.momo.savanger.constants.Lengths;
import com.momo.savanger.constants.ValidationMessages;
import com.momo.savanger.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

@Data
@ValidRevisionBalance
public class CreateRevisionDto {

    private BigDecimal balance;

    @Length(max = Lengths.MAX_VARCHAR, message = ValidationMessages.TEXT_MUST_BE_BETWEEN)
    private String comment;

    @NotNull
    @CanAccessBudget(permission = BudgetPermission.PERFORM_REVISION)
    private Long budgetId;

}
