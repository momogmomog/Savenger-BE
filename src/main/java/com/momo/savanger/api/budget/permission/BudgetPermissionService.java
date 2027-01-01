package com.momo.savanger.api.budget.permission;

import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.dto.BudgetFullDto;
import com.momo.savanger.api.budget.dto.BudgetSimpleDto;
import com.momo.savanger.api.budget.permission.dto.BudgetAccessDto;
import com.momo.savanger.api.budget.permission.dto.BudgetParticipantDto;
import com.momo.savanger.api.budget.permission.dto.PermissionMetadataDto;
import com.momo.savanger.api.transaction.Transaction;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.recurring.RecurringTransaction;
import com.momo.savanger.api.user.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface BudgetPermissionService {

    PermissionMetadataDto getMetadata();

    Set<BudgetPermission> resolveRequestedPermissions(
            BudgetRolePreset rolePreset,
            Collection<BudgetPermission> requestedPermissions);

    Optional<BudgetAccessDto> getUserAccess(User user, Long budgetId);

    Optional<BudgetAccessDto> getUserAccess(Long userId, Budget budget);

    boolean isMember(Long userId, Long budgetId, boolean onlyEnabled);

    boolean hasPermission(User user, Long budgetId, BudgetPermission permission, boolean onlyEnabled);

    BudgetAccessDto requirePermission(User user, Long budgetId, BudgetPermission permission);

    BudgetAccessDto requirePermission(
            User user,
            Long budgetId,
            BudgetPermission permission,
            boolean onlyEnabled);

    void requireNotCompensate(TransactionType type);

    void requireNotSystemOrRevisedTransaction(Transaction transaction);

    void requireCanCreateTransaction(
            User user,
            Long budgetId,
            TransactionType type,
            Long categoryId);

    void requireCanEditTransaction(
            User user,
            Transaction existing,
            Long requestedBudgetId,
            TransactionType newType,
            Long newCategoryId);

    void requireCanDeleteTransaction(User user, Transaction existing);

    void requireCanExecuteRecurringTransaction(
            User user,
            RecurringTransaction recurringTransaction,
            TransactionType effectiveType,
            Long effectiveCategoryId);

    void requireCanAssignParticipant(
            User actor,
            Budget budget,
            Long targetUserId,
            Set<BudgetPermission> normalizedPermissions,
            Set<Long> allowedCategoryIds);

    void requireCanUpdateParticipant(
            User actor,
            Budget budget,
            Long targetUserId,
            Set<BudgetPermission> normalizedPermissions,
            Set<Long> allowedCategoryIds);

    void requireCanUnassignParticipant(User actor, Budget budget, Long targetUserId);

    void saveParticipantPermissions(
            Long budgetId,
            Long userId,
            Set<BudgetPermission> permissions,
            Set<Long> allowedCategoryIds);

    void deleteParticipantPermissions(Long budgetId, Long userId);

    List<BudgetParticipantDto> getParticipantsWithPermissions(Budget budget);

    BudgetFullDto enrichBudgetFullDto(BudgetFullDto dto, Budget budget, User currentUser);

    BudgetSimpleDto enrichBudgetSimpleDto(BudgetSimpleDto dto, Budget budget, User currentUser);
}
