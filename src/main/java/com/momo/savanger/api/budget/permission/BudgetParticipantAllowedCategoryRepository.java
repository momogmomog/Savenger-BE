package com.momo.savanger.api.budget.permission;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BudgetParticipantAllowedCategoryRepository
        extends JpaRepository<BudgetParticipantAllowedCategory, Long> {

    List<BudgetParticipantAllowedCategory> findByBudgetIdAndUserId(Long budgetId, Long userId);

    List<BudgetParticipantAllowedCategory> findByBudgetId(Long budgetId);

    void deleteByBudgetIdAndUserId(Long budgetId, Long userId);
}
