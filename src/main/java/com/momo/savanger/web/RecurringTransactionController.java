package com.momo.savanger.web;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.transaction.dto.CreateTransactionDto;
import com.momo.savanger.api.transaction.recurring.CreateRecurringTransactionDto;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionDto;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionExecutionService;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionMapper;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionQuery;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionService;
import com.momo.savanger.api.transaction.recurring.constraints.ValidRecurringTransaction;
import com.momo.savanger.api.user.User;
import com.momo.savanger.constants.Endpoints;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@PreAuthorize("isFullyAuthenticated()")
public class RecurringTransactionController {

    private final RecurringTransactionService recurringTransactionService;
    private final RecurringTransactionExecutionService recurringTransactionExecutionService;
    private final RecurringTransactionMapper recurringTransactionMapper;
    private final BudgetPermissionService budgetPermissionService;

    @PostMapping(Endpoints.PREPAYMENT_PAY)
    public RecurringTransactionDto pay(
            @PathVariable("rTransactionId") @ValidRecurringTransaction(
                    permission = BudgetPermission.PAY_PREPAYMENTS
            ) Long rTransactionId) {

        return this.recurringTransactionMapper.toRecurringTransactionDto(
                this.recurringTransactionExecutionService.payPrepayment(rTransactionId)
        );
    }

    @PostMapping(Endpoints.RECURRING_TRANSACTIONS)
    public RecurringTransactionDto createRecurringTransaction(
            @Valid @RequestBody CreateRecurringTransactionDto dto,
            @AuthenticationPrincipal User user) {
        this.budgetPermissionService.requirePermission(
                user,
                dto.getBudgetId(),
                BudgetPermission.MANAGE_RECURRING_TRANSACTIONS
        );
        this.budgetPermissionService.requireNotCompensate(dto.getType());
        return this.recurringTransactionMapper.toRecurringTransactionDto(
                this.recurringTransactionService.create(dto)
        );
    }

    @GetMapping(Endpoints.RECURRING_TRANSACTION)
    public RecurringTransactionDto getRecurringTransaction(
            @PathVariable @ValidRecurringTransaction Long id) {
        return this.recurringTransactionMapper.toRecurringTransactionDto(
                this.recurringTransactionService.findByIdFetchAll(id)
        );
    }

    @PutMapping(Endpoints.RECURRING_TRANSACTION)
    public RecurringTransactionDto editRecurringTransaction(
            @PathVariable @ValidRecurringTransaction(
                    permission = BudgetPermission.MANAGE_RECURRING_TRANSACTIONS
            ) Long id,
            @Valid @RequestBody CreateRecurringTransactionDto dto) {
        this.budgetPermissionService.requireNotCompensate(dto.getType());
        return this.recurringTransactionMapper.toRecurringTransactionDto(
                this.recurringTransactionService.edit(id, dto)
        );
    }

    @PostMapping(Endpoints.RECURRING_TRANSACTIONS_SEARCH)
    public PagedModel<RecurringTransactionDto> searchRecurringTransactions(
            @Valid @RequestBody RecurringTransactionQuery query) {
        return new PagedModel<>(
                this.recurringTransactionService
                        .search(query)
                        .map(this.recurringTransactionMapper::toRecurringTransactionDto)
        );
    }

    @PostMapping(Endpoints.RECURRING_TRANSACTIONS_EXECUTE)
    public RecurringTransactionDto execute(
            @PathVariable @ValidRecurringTransaction Long rTransactionId,
            @Valid @RequestBody CreateTransactionDto transactionOverridesDto) {

        return this.recurringTransactionMapper.toRecurringTransactionDto(
                this.recurringTransactionExecutionService.execute(
                        rTransactionId,
                        transactionOverridesDto
                )
        );
    }
}
