package com.momo.savanger.api.debt;

import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.budget.dto.BudgetStatistics;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.transaction.dto.CreateTransactionDto;
import com.momo.savanger.api.transaction.recurring.RecurringTransaction;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import com.momo.savanger.constants.EntityGraphs;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DebtServiceImpl implements DebtService {

    private final DebtRepository debtRepository;

    private final DebtMapper debtMapper;

    private final TransactionService transactionService;

    private final BudgetService budgetService;

    private final BudgetPermissionService budgetPermissionService;

    @Override
    public Debt findById(Long id) {
        return this.debtRepository.findById(id)
                .orElseThrow(() -> ApiException.with(ApiErrorCode.ERR_0013));
    }

    @Override
    public Debt findAndFetchDetails(Long id) {
        return this.debtRepository.findDebtById(id)
                .orElseThrow(() -> ApiException.with(ApiErrorCode.ERR_0013));
    }

    @Override
    @Transactional
    public Debt create(CreateDebtDto dto) {

        final BudgetStatistics lender = this.budgetService.getStatistics(dto.getLenderBudgetId());

        if (dto.getDebtAmount().compareTo(lender.getRealBalance()) > 0) {
            throw ApiException.with(ApiErrorCode.ERR_0014);
        }

        final Debt debt = this.findDebt(dto.getReceiverBudgetId(),
                dto.getLenderBudgetId()
        ).orElse(new Debt());

        this.debtMapper.mergeIntoDebt(dto, debt);

        if (debt.getAmount() == null) {
            debt.setAmount(BigDecimal.ZERO);
        }

        debt.setAmount(debt.getAmount().add(dto.getDebtAmount()));

        this.debtRepository.save(debt);

        this.transactionService.createDebtTransactions(debt, dto.getDebtAmount());

        return this.findAndFetchDetails(debt.getId());
    }

    @Override
    public Debt pay(Long id, PayDebtDto dto) {
        return this.pay(id, dto, null, null);
    }

    @Override
    public Debt pay(
            Long id,
            PayDebtDto dto,
            RecurringTransaction recurringTransaction,
            CreateTransactionDto transactionOverride
    ) {

        final Debt debt = this.findById(id);

        final User user = SecurityUtils.getCurrentUser();
        this.budgetPermissionService.requirePermission(
                user,
                debt.getReceiverBudgetId(),
                BudgetPermission.PAY_DEBTS
        );
        this.budgetPermissionService.requirePermission(
                user,
                debt.getLenderBudgetId(),
                BudgetPermission.PAY_DEBTS
        );

        final BudgetStatistics receiverBudget = budgetService.getStatistics(
                debt.getReceiverBudgetId());

        if (debt.getAmount().compareTo(dto.getAmount()) < 0) {
            dto.setAmount(debt.getAmount());
        }

        if (receiverBudget.getRealBalance().compareTo(dto.getAmount()) < 0) {
            throw ApiException.with(ApiErrorCode.ERR_0014);
        }

        debt.setAmount(debt.getAmount().subtract(dto.getAmount()));

        this.debtRepository.save(debt);

        this.transactionService.payDebtTransaction(
                debt,
                dto.getAmount(),
                recurringTransaction,
                transactionOverride
        );

        return debt;
    }

    @Override
    public Optional<Debt> findDebt(Long receiverBudgetId, Long lenderBudgetId) {
        final Specification<Debt> specification = DebtSpecifications.lenderBudgetIdEquals(
                        lenderBudgetId)
                .and(DebtSpecifications.receiverBudgetIdEquals(receiverBudgetId));

        return this.debtRepository.findAll(specification, null).stream().findFirst();
    }

    private Boolean isPermitted(Debt debt) {
        final User user = SecurityUtils.getCurrentUser();

        return this.budgetPermissionService.hasPermission(
                user,
                debt.getReceiverBudgetId(),
                BudgetPermission.PAY_DEBTS,
                true
        ) && this.budgetPermissionService.hasPermission(
                user,
                debt.getLenderBudgetId(),
                BudgetPermission.PAY_DEBTS,
                true
        );
    }

    @Override
    public Boolean isValid(Long id, Long budgetId) {

        try {
            final Debt debt = this.findDebtIfExists(id, budgetId).orElse(null);

            return debt != null && this.isPermitted(debt);
        } catch (ApiException e) {
            return false;
        }
    }

    @Override
    public Optional<Debt> findDebtIfExists(Long id, Long budgetId) {
        final Specification<Debt> specification = DebtSpecifications.idEquals(id)
                .and(DebtSpecifications.receiverBudgetIdEquals(budgetId)
                        .or(DebtSpecifications.lenderBudgetIdEquals(budgetId)));

        final List<Debt> debts = this.debtRepository.findAll(
                specification,
                null
        );
        return debts.stream().findFirst();
    }

    @Override
    public Page<Debt> search(DebtQuery query) {
        final Long userId = SecurityUtils.getCurrentUser().getId();
        final Specification<Debt> specification = DebtSpecifications
                .sort(query.getSort())
                .and(DebtSpecifications.receiverBudgetIdEquals(query.getReceiverBudgetId()))
                .and(DebtSpecifications.lenderBudgetIdEquals(query.getLenderBudgetId()))
                .and(DebtSpecifications.receiverNameContains(query.getReceiverName()))
                .and(DebtSpecifications.lenderNameContains(query.getLenderName()))
                .and(DebtSpecifications.budgetIdIn(query.getBudgetIds()))
                .and(DebtSpecifications.betweenAmount(query.getAmount()))
                .and(DebtSpecifications.canAccessAtLeastOneBudget(userId));

        return this.debtRepository.findAll(
                specification,
                query.getPage(),
                EntityGraphs.DEBT_ALL
        );
    }
}
