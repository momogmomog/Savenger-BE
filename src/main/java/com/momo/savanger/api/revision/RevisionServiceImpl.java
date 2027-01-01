package com.momo.savanger.api.revision;

import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.budget.dto.BudgetStatistics;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RevisionServiceImpl implements RevisionService {

    private final RevisionRepository revisionRepository;

    private final RevisionMapper revisionMapper;

    private final BudgetService budgetService;

    private final TransactionService transactionService;

    @Override
    public Revision findById(Long id) {
        return this.revisionRepository.findById(id).orElseThrow(() ->
                ApiException.with(ApiErrorCode.ERR_0012));
    }

    @Override
    public Optional<Revision> findByIdIfExists(Long id) {
        return this.revisionRepository.findById(id);
    }

    @Override
    @Transactional
    public Revision create(CreateRevisionDto dto) {

        final Revision revision = this.revisionMapper.toRevision(dto);

        final BudgetStatistics statistics = this.budgetService.getStatistics(
                dto.getBudgetId());

        if (!statistics.isRealBalanceNonNegative(dto.getBalance())) {
            throw ApiException.with(ApiErrorCode.ERR_0029);
        }

        final Budget budget = statistics.getBudget();

        revision.setRevisionDate(LocalDateTime.now());

        revision.setAutoRevise(false);

        revision.setBudgetCap(budget.getBudgetCap());
        revision.setBudgetStartDate(budget.getDateStarted());

        if (dto.getBalance() != null) {
            if (revision.getBalance().compareTo(statistics.getBalance()) != 0) {
                final BigDecimal compensationAmount = dto.getBalance()
                        .subtract(statistics.getBalance());
                this.transactionService.createCompensationTransaction(
                        dto.getBudgetId(),
                        compensationAmount
                );

                revision.setCompensationAmount(compensationAmount);
            }

            revision.setBalance(dto.getBalance());
        } else {
            revision.setBalance(statistics.getBalance());
        }

        revision.setEarningsAmount(statistics.getEarningsAmount());
        revision.setExpensesAmount(statistics.getExpensesAmount());
        revision.setDebtLendedAmount(statistics.getDebtLendedAmount());
        revision.setDebtReceivedAmount(statistics.getDebtReceivedAmount());
        revision.setPrepaymentsAmount(statistics.getPrepaymentsAmount());

        this.revisionRepository.saveAndFlush(revision);

        this.budgetService.updateBudgetAfterRevision(revision.getBudgetId(), revision);

        this.transactionService.reviseTransactions(dto.getBudgetId(), revision.getId());

        return this.findById(revision.getId());
    }

    @Override
    public Page<Revision> search(RevisionQuery query) {
        final Specification<Revision> spec = RevisionSpecifications
                .sort(query.getSort())
                .and(RevisionSpecifications.budgetIdEquals(query.getBudgetId()))
                .and(RevisionSpecifications.betweenRevisionDate(query.getRevisionDate()))
                .and(RevisionSpecifications.betweenBudgetStartDate(query.getBudgetStartDate()))
                .and(RevisionSpecifications.isAutoRevise(query.getAutoRevise()))
                .and(RevisionSpecifications.maybeContainsComment(query.getComment()));

        return this.revisionRepository.findAll(
                spec,
                query.getPage(),
                null
        );
    }
}
