package com.momo.savanger.api.budget.permission;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BudgetParticipantPermissionRepository
        extends JpaRepository<BudgetParticipantPermission, Long> {

    List<BudgetParticipantPermission> findByBudgetIdAndUserId(Long budgetId, Long userId);

    List<BudgetParticipantPermission> findByBudgetId(Long budgetId);

    void deleteByBudgetIdAndUserId(Long budgetId, Long userId);
}
