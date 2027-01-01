package com.momo.savanger.api.prepayment;

import com.momo.savanger.api.budget.constraints.CanAccessBudget;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.prepayment.constraints.IsBudgetBalanceBigger;
import com.momo.savanger.api.prepayment.constraints.ValidPrepaymentDto;
import com.momo.savanger.api.transaction.recurring.CreateRecurringTransactionDto;
import com.momo.savanger.constants.Lengths;
import com.momo.savanger.constraints.MinValueZero;
import com.momo.savanger.constraints.NotNull;
import com.momo.savanger.constraints.OneMustBeNull;
import com.momo.savanger.constraints.OneMustNotBeNull;
import com.momo.savanger.converter.DateTimeConverter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@OneMustBeNull(fieldOne = "recurringTransactionId", fieldTwo = "recurringTransaction")
@OneMustNotBeNull(fields = {"recurringTransactionId", "recurringTransaction"})
@ValidPrepaymentDto
@IsBudgetBalanceBigger
public class CreatePrepaymentDto {

    @MinValueZero
    @NotNull
    private BigDecimal amount;

    @Size(min = 2, max = Lengths.MAX_NAME)
    @NotNull
    private String name;

    @DateTimeConverter
    @NotNull
    private LocalDateTime paidUntil;

    @CanAccessBudget(permission = BudgetPermission.MANAGE_PREPAYMENTS)
    @NotNull
    private Long budgetId;

    private Long recurringTransactionId;

    @Valid
    private CreateRecurringTransactionDto recurringTransaction;

}
