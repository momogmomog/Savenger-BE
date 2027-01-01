package com.momo.savanger.api.transaction.recurring;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.debt.Debt;
import com.momo.savanger.api.debt.DebtService;
import com.momo.savanger.api.debt.PayDebtDto;
import com.momo.savanger.api.prepayment.Prepayment;
import com.momo.savanger.api.prepayment.PrepaymentService;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.dto.CreateTransactionDto;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecurringTransactionExecutionServiceImpl implements
        RecurringTransactionExecutionService {

    private final PrepaymentService prepaymentService;
    private final DebtService debtService;
    private final RecurringTransactionService recurringTransactionService;
    private final TransactionService transactionService;
    private final BudgetPermissionService budgetPermissionService;

    @Override
    @Transactional
    public RecurringTransaction payPrepayment(Long recurringTransactionId) {
        final RecurringTransaction rTransaction = this.recurringTransactionService
                .findByIdFetchAll(recurringTransactionId);
        this.budgetPermissionService.requirePermission(
                SecurityUtils.getCurrentUser(),
                rTransaction.getBudgetId(),
                BudgetPermission.PAY_PREPAYMENTS
        );
        return this.payPrepayment(rTransaction, null);
    }

    private RecurringTransaction payPrepayment(
            RecurringTransaction recurringTransaction,
            CreateTransactionDto transactionOverride
    ) {
        final Prepayment prepayment = recurringTransaction.getPrepayment();
        if (prepayment == null) {
            throw ApiException.with(ApiErrorCode.ERR_0015);
        }

        if (prepayment.getRemainingAmount().compareTo(recurringTransaction.getAmount()) < 0) {
            recurringTransaction.setAmount(prepayment.getRemainingAmount());
        }

        if (transactionOverride != null
                && transactionOverride.getAmount() != null
                && prepayment.getRemainingAmount().compareTo(transactionOverride.getAmount()) < 0) {
            transactionOverride.setAmount(prepayment.getRemainingAmount());
        }

        final var updatedRecurringTransaction = this.execute(
                recurringTransaction,
                transactionOverride
        );

        this.prepaymentService.updatePrepaymentAfterPay(prepayment);

        //TODO: TEST scenarios:
        // Recurring transaction completes before prepayment
        if (prepayment.getCompleted()) {
            recurringTransaction.setCompleted(true);
            return this.recurringTransactionService.updateRecurringTransaction(
                    recurringTransaction);
        } else if (updatedRecurringTransaction.getCompleted()) {
            throw ApiException.with(ApiErrorCode.ERR_0023);
        }

        return updatedRecurringTransaction;
    }

    @Override
    @Transactional
    public RecurringTransaction execute(
            Long recurringTransactionId,
            CreateTransactionDto transactionOverride) {
        final var rTransaction = this.recurringTransactionService.findByIdFetchAll(
                recurringTransactionId);

        if (transactionOverride != null) {
            if (transactionOverride.getBudgetId() != null
                    && !Objects.equals(transactionOverride.getBudgetId(),
                    rTransaction.getBudgetId())) {
                throw ApiException.with(ApiErrorCode.ERR_0024);
            }
            this.budgetPermissionService.requireNotCompensate(transactionOverride.getType());
        }

        final User user = SecurityUtils.getCurrentUser();

        if (rTransaction.getPrepaymentId() != null) {
            this.budgetPermissionService.requirePermission(
                    user,
                    rTransaction.getBudgetId(),
                    BudgetPermission.PAY_PREPAYMENTS
            );
            return this.payPrepayment(rTransaction, transactionOverride);
        }

        if (rTransaction.getDebtId() != null) {
            return this.payDebt(rTransaction, transactionOverride);
        }

        final TransactionType effectiveType = transactionOverride != null
                && transactionOverride.getType() != null
                ? transactionOverride.getType()
                : rTransaction.getType();
        final Long effectiveCategoryId = transactionOverride != null
                && transactionOverride.getCategoryId() != null
                ? transactionOverride.getCategoryId()
                : rTransaction.getCategoryId();

        this.budgetPermissionService.requireCanExecuteRecurringTransaction(
                user,
                rTransaction,
                effectiveType,
                effectiveCategoryId
        );

        return this.execute(
                rTransaction,
                transactionOverride
        );
    }

    private RecurringTransaction payDebt(
            RecurringTransaction recurringTransaction,
            CreateTransactionDto transactionOverride
    ) {
        final PayDebtDto payDebtDto = new PayDebtDto();
        if (transactionOverride != null && transactionOverride.getAmount() != null) {
            payDebtDto.setAmount(transactionOverride.getAmount());
        } else {
            payDebtDto.setAmount(recurringTransaction.getAmount());
        }

        final Debt debt = this.debtService.pay(
                recurringTransaction.getDebtId(),
                payDebtDto,
                recurringTransaction,
                transactionOverride
        );

        this.recurringTransactionService.advanceRecurringTransaction(
                recurringTransaction
        );

        if (debt.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            recurringTransaction.setCompleted(true);
        }

        return this.recurringTransactionService.updateRecurringTransaction(
                recurringTransaction
        );
    }

    private RecurringTransaction execute(
            RecurringTransaction recurringTransaction,
            CreateTransactionDto transactionOverride
    ) {
        this.transactionService.createFromRecurringTransaction(
                recurringTransaction,
                transactionOverride
        );
        this.recurringTransactionService.advanceRecurringTransaction(
                recurringTransaction
        );
        return this.recurringTransactionService.updateRecurringTransaction(
                recurringTransaction
        );
    }
}
