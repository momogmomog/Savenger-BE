package com.momo.savanger.api.budget.permission;

import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.BudgetRepository;
import com.momo.savanger.api.budget.BudgetSpecifications;
import com.momo.savanger.api.budget.dto.BudgetFullDto;
import com.momo.savanger.api.budget.dto.BudgetSimpleDto;
import com.momo.savanger.api.budget.permission.dto.BudgetAccessDto;
import com.momo.savanger.api.budget.permission.dto.BudgetParticipantDto;
import com.momo.savanger.api.budget.permission.dto.PermissionMetadataDto;
import com.momo.savanger.api.budget.permission.dto.PermissionMetadataDto.PermissionDefinitionDto;
import com.momo.savanger.api.budget.permission.dto.PermissionMetadataDto.RolePresetDefinitionDto;
import com.momo.savanger.api.category.CategoryRepository;
import com.momo.savanger.api.transaction.Transaction;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.recurring.RecurringTransaction;
import com.momo.savanger.api.user.User;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BudgetPermissionServiceImpl implements BudgetPermissionService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final BudgetParticipantPermissionRepository permissionRepository;
    private final BudgetParticipantAllowedCategoryRepository allowedCategoryRepository;

    @Override
    public PermissionMetadataDto getMetadata() {
        final List<PermissionDefinitionDto> permissionDefs = Arrays.stream(BudgetPermission.values())
                .map(p -> new PermissionDefinitionDto(
                        p,
                        p.getParent(),
                        p.getGroup(),
                        p.getLabel(),
                        p.getDescription(),
                        p.isAssignable()
                ))
                .toList();

        final List<RolePresetDefinitionDto> presetDefs = Arrays.stream(BudgetRolePreset.values())
                .map(preset -> new RolePresetDefinitionDto(
                        preset,
                        preset.getLabel(),
                        preset.getDescription(),
                        preset.isAssignable(),
                        preset.getPermissions(),
                        BudgetPermission.expandEffectivePermissions(preset.getPermissions())
                ))
                .toList();

        return new PermissionMetadataDto(permissionDefs, presetDefs);
    }

    @Override
    public Set<BudgetPermission> resolveRequestedPermissions(
            BudgetRolePreset rolePreset,
            Collection<BudgetPermission> requestedPermissions) {
        if (rolePreset == BudgetRolePreset.OWNER) {
            throw ApiException.with(ApiErrorCode.ERR_0027, "OWNER role cannot be assigned");
        }
        if (requestedPermissions != null && requestedPermissions.contains(BudgetPermission.OWNER)) {
            throw ApiException.with(ApiErrorCode.ERR_0027, "OWNER permission cannot be assigned");
        }

        if (requestedPermissions != null && !requestedPermissions.isEmpty()) {
            return BudgetPermission.normalizeParticipantPermissions(requestedPermissions);
        }

        if (rolePreset != null && rolePreset.isAssignable()) {
            return BudgetPermission.normalizeParticipantPermissions(rolePreset.getPermissions());
        }

        return EnumSet.of(BudgetPermission.VIEW_BUDGET);
    }

    @Override
    public Optional<BudgetAccessDto> getUserAccess(User user, Long budgetId) {
        if (user == null || budgetId == null) {
            return Optional.empty();
        }
        final Optional<Budget> budgetOpt = this.budgetRepository.findById(budgetId);
        if (budgetOpt.isEmpty()) {
            return Optional.empty();
        }
        return this.getUserAccess(user.getId(), budgetOpt.get());
    }

    @Override
    public Optional<BudgetAccessDto> getUserAccess(Long userId, Budget budget) {
        if (userId == null || budget == null) {
            return Optional.empty();
        }

        if (Objects.equals(budget.getOwnerId(), userId)) {
            final Set<BudgetPermission> granted = EnumSet.of(BudgetPermission.OWNER);
            final Set<BudgetPermission> effective = BudgetPermission.expandEffectivePermissions(
                    granted);
            return Optional.of(BudgetAccessDto.builder()
                    .owner(true)
                    .rolePreset(BudgetRolePreset.OWNER)
                    .permissions(granted)
                    .effectivePermissions(effective)
                    .allowedCategoryIds(Set.of())
                    .allowedTransactionTypes(
                            EnumSet.of(TransactionType.EXPENSE, TransactionType.INCOME))
                    .build());
        }

        if (!this.isParticipant(userId, budget.getId())) {
            return Optional.empty();
        }

        final Set<BudgetPermission> stored = this.permissionRepository
                .findByBudgetIdAndUserId(budget.getId(), userId)
                .stream()
                .map(BudgetParticipantPermission::getPermission)
                .collect(Collectors.toSet());

        final Set<BudgetPermission> normalized = BudgetPermission.normalizeParticipantPermissions(
                stored);
        final Set<BudgetPermission> effective = BudgetPermission.expandEffectivePermissions(
                normalized);

        final Set<Long> allowedCategories = this.allowedCategoryRepository
                .findByBudgetIdAndUserId(budget.getId(), userId)
                .stream()
                .map(BudgetParticipantAllowedCategory::getCategoryId)
                .collect(Collectors.toSet());

        final BudgetRolePreset preset = BudgetRolePreset.resolvePreset(
                false,
                effective,
                allowedCategories
        );

        return Optional.of(BudgetAccessDto.builder()
                .owner(false)
                .rolePreset(preset)
                .permissions(normalized)
                .effectivePermissions(effective)
                .allowedCategoryIds(allowedCategories)
                .allowedTransactionTypes(this.computeAllowedTransactionTypes(effective))
                .build());
    }

    @Override
    public boolean isMember(Long userId, Long budgetId, boolean onlyEnabled) {
        if (userId == null || budgetId == null) {
            return false;
        }
        final Specification<Budget> specification = BudgetSpecifications.idEquals(budgetId)
                .and(onlyEnabled ? BudgetSpecifications.isActive() : Specification.where(null))
                .and(
                        BudgetSpecifications.ownerIdEquals(userId)
                                .or(BudgetSpecifications.containsParticipant(userId))
                );
        return this.budgetRepository.exists(specification);
    }

    @Override
    public boolean hasPermission(
            User user,
            Long budgetId,
            BudgetPermission permission,
            boolean onlyEnabled) {
        if (user == null || budgetId == null || permission == null) {
            return false;
        }
        final Optional<Budget> budgetOpt = this.budgetRepository.findById(budgetId);
        if (budgetOpt.isEmpty()) {
            return false;
        }
        final Budget budget = budgetOpt.get();
        if (onlyEnabled && !Boolean.TRUE.equals(budget.getActive())) {
            return false;
        }

        return this.getUserAccess(user.getId(), budget)
                .map(access -> permission.isContainedIn(access.getPermissions()))
                .orElse(false);
    }

    @Override
    public BudgetAccessDto requirePermission(
            User user,
            Long budgetId,
            BudgetPermission permission) {
        return this.requirePermission(user, budgetId, permission, true);
    }

    @Override
    public BudgetAccessDto requirePermission(
            User user,
            Long budgetId,
            BudgetPermission permission,
            boolean onlyEnabled) {
        if (budgetId == null) {
            throw ApiException.with(ApiErrorCode.ERR_0004);
        }

        final Budget budget = this.budgetRepository.findById(budgetId)
                .orElseThrow(() -> ApiException.with(ApiErrorCode.ERR_0004));

        final BudgetAccessDto access = this.getUserAccess(user.getId(), budget)
                .orElseThrow(() -> ApiException.with(ApiErrorCode.ERR_0025));

        if (onlyEnabled && !Boolean.TRUE.equals(budget.getActive())) {
            throw ApiException.with(ApiErrorCode.ERR_0028);
        }

        if (!permission.isContainedIn(access.getPermissions())) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0025,
                    String.format("Missing required permission: %s", permission.name())
            );
        }

        return access;
    }

    @Override
    public void requireNotCompensate(TransactionType type) {
        if (type == TransactionType.COMPENSATE) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0026,
                    "COMPENSATE transaction type is reserved for system revisions"
            );
        }
    }

    @Override
    public void requireNotSystemOrRevisedTransaction(Transaction transaction) {
        if (transaction.getRevisionId() != null
                || transaction.getDebtId() != null
                || transaction.getPrepaymentId() != null
                || transaction.getTransferTransactionId() != null
                || transaction.getType() == TransactionType.COMPENSATE) {
            throw ApiException.with(ApiErrorCode.ERR_0026);
        }
    }

    @Override
    public void requireCanCreateTransaction(
            User user,
            Long budgetId,
            TransactionType type,
            Long categoryId) {
        this.requireNotCompensate(type);

        final BudgetPermission required = type == TransactionType.INCOME
                ? BudgetPermission.CREATE_INCOME_TRANSACTION
                : BudgetPermission.CREATE_EXPENSE_TRANSACTION;

        final BudgetAccessDto access = this.requirePermission(user, budgetId, required, true);
        this.requireCategoryAllowed(access, categoryId);
    }

    @Override
    public void requireCanEditTransaction(
            User user,
            Transaction existing,
            Long requestedBudgetId,
            TransactionType newType,
            Long newCategoryId) {
        this.requireNotCompensate(newType);

        if (requestedBudgetId != null && !Objects.equals(existing.getBudgetId(), requestedBudgetId)) {
            throw ApiException.with(ApiErrorCode.ERR_0024);
        }

        final boolean isOwn = existing.getUserId() != null
                && Objects.equals(existing.getUserId(), user.getId());
        final BudgetPermission required = isOwn
                ? BudgetPermission.EDIT_OWN_TRANSACTIONS
                : BudgetPermission.EDIT_ANY_TRANSACTIONS;

        // Check membership & permission before leaking whether system locks apply to unauthorized users
        final BudgetAccessDto access = this.requirePermission(
                user,
                existing.getBudgetId(),
                required,
                true
        );

        this.requireNotSystemOrRevisedTransaction(existing);

        this.requireTransactionTypeAllowedForMutation(access, existing.getType());
        this.requireTransactionTypeAllowedForMutation(access, newType);

        this.requireCategoryAllowed(access, existing.getCategoryId());
        this.requireCategoryAllowed(access, newCategoryId);
    }

    @Override
    public void requireCanDeleteTransaction(User user, Transaction existing) {
        final boolean isOwn = existing.getUserId() != null
                && Objects.equals(existing.getUserId(), user.getId());
        final BudgetPermission required = isOwn
                ? BudgetPermission.DELETE_OWN_TRANSACTIONS
                : BudgetPermission.DELETE_ANY_TRANSACTIONS;

        final BudgetAccessDto access = this.requirePermission(
                user,
                existing.getBudgetId(),
                required,
                true
        );

        this.requireNotSystemOrRevisedTransaction(existing);

        this.requireTransactionTypeAllowedForMutation(access, existing.getType());
        this.requireCategoryAllowed(access, existing.getCategoryId());
    }

    @Override
    public void requireCanExecuteRecurringTransaction(
            User user,
            RecurringTransaction recurringTransaction,
            TransactionType effectiveType,
            Long effectiveCategoryId) {
        this.requireNotCompensate(effectiveType);

        final BudgetAccessDto access = this.requirePermission(
                user,
                recurringTransaction.getBudgetId(),
                BudgetPermission.EXECUTE_RECURRING_TRANSACTIONS,
                true
        );

        this.requireTransactionTypeAllowedForMutation(access, effectiveType);
        this.requireCategoryAllowed(access, effectiveCategoryId);
    }

    @Override
    public void requireCanAssignParticipant(
            User actor,
            Budget budget,
            Long targetUserId,
            Set<BudgetPermission> normalizedPermissions,
            Set<Long> allowedCategoryIds) {
        final BudgetAccessDto actorAccess = this.requirePermission(
                actor,
                budget.getId(),
                BudgetPermission.MANAGE_PARTICIPANTS,
                true
        );

        this.validateTargetNotOwner(budget, targetUserId);
        this.validateCategoriesBelongToBudget(budget.getId(), allowedCategoryIds);
        this.enforceAntiEscalationForRequestedGrant(
                actor,
                actorAccess,
                targetUserId,
                normalizedPermissions,
                allowedCategoryIds
        );
    }

    @Override
    public void requireCanUpdateParticipant(
            User actor,
            Budget budget,
            Long targetUserId,
            Set<BudgetPermission> normalizedPermissions,
            Set<Long> allowedCategoryIds) {
        final BudgetAccessDto actorAccess = this.requirePermission(
                actor,
                budget.getId(),
                BudgetPermission.MANAGE_PARTICIPANTS,
                true
        );

        this.validateTargetNotOwner(budget, targetUserId);
        this.validateCategoriesBelongToBudget(budget.getId(), allowedCategoryIds);

        if (!actorAccess.isOwner()) {
            this.enforceCanManageExistingTarget(actor, actorAccess, budget, targetUserId);
            this.enforceAntiEscalationForRequestedGrant(
                    actor,
                    actorAccess,
                    targetUserId,
                    normalizedPermissions,
                    allowedCategoryIds
            );
        }
    }

    @Override
    public void requireCanUnassignParticipant(User actor, Budget budget, Long targetUserId) {
        final BudgetAccessDto actorAccess = this.requirePermission(
                actor,
                budget.getId(),
                BudgetPermission.MANAGE_PARTICIPANTS,
                true
        );

        this.validateTargetNotOwner(budget, targetUserId);

        if (!actorAccess.isOwner()) {
            this.enforceCanManageExistingTarget(actor, actorAccess, budget, targetUserId);
        }
    }

    @Override
    @Transactional
    public void saveParticipantPermissions(
            Long budgetId,
            Long userId,
            Set<BudgetPermission> permissions,
            Set<Long> allowedCategoryIds) {
        final Set<BudgetPermission> normalized = BudgetPermission.normalizeParticipantPermissions(
                permissions);

        this.permissionRepository.deleteByBudgetIdAndUserId(budgetId, userId);
        this.allowedCategoryRepository.deleteByBudgetIdAndUserId(budgetId, userId);
        this.permissionRepository.flush();
        this.allowedCategoryRepository.flush();

        final List<BudgetParticipantPermission> permissionEntities = normalized.stream()
                .map(p -> new BudgetParticipantPermission(budgetId, userId, p))
                .toList();
        this.permissionRepository.saveAllAndFlush(permissionEntities);

        if (allowedCategoryIds != null && !allowedCategoryIds.isEmpty()) {
            final List<BudgetParticipantAllowedCategory> categoryEntities = allowedCategoryIds
                    .stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .map(catId -> new BudgetParticipantAllowedCategory(budgetId, userId, catId))
                    .toList();
            this.allowedCategoryRepository.saveAllAndFlush(categoryEntities);
        }
    }

    @Override
    @Transactional
    public void deleteParticipantPermissions(Long budgetId, Long userId) {
        this.permissionRepository.deleteByBudgetIdAndUserId(budgetId, userId);
        this.allowedCategoryRepository.deleteByBudgetIdAndUserId(budgetId, userId);
    }

    @Override
    public List<BudgetParticipantDto> getParticipantsWithPermissions(Budget budget) {
        if (budget == null || budget.getParticipants() == null || budget.getParticipants().isEmpty()) {
            return List.of();
        }

        final Map<Long, Set<BudgetPermission>> permsByUser = new HashMap<>();
        for (BudgetParticipantPermission row : this.permissionRepository.findByBudgetId(
                budget.getId())) {
            permsByUser.computeIfAbsent(row.getUserId(), k -> new HashSet<>())
                    .add(row.getPermission());
        }

        final Map<Long, Set<Long>> catsByUser = new HashMap<>();
        for (BudgetParticipantAllowedCategory row : this.allowedCategoryRepository.findByBudgetId(
                budget.getId())) {
            catsByUser.computeIfAbsent(row.getUserId(), k -> new HashSet<>())
                    .add(row.getCategoryId());
        }

        final List<BudgetParticipantDto> result = new ArrayList<>();
        for (User participant : budget.getParticipants()) {
            final Set<BudgetPermission> normalized = BudgetPermission
                    .normalizeParticipantPermissions(permsByUser.get(participant.getId()));
            final Set<BudgetPermission> effective = BudgetPermission.expandEffectivePermissions(
                    normalized);
            final Set<Long> allowedCats = catsByUser.getOrDefault(participant.getId(), Set.of());
            final BudgetRolePreset preset = BudgetRolePreset.resolvePreset(
                    false,
                    effective,
                    allowedCats
            );

            result.add(BudgetParticipantDto.builder()
                    .id(participant.getId())
                    .username(participant.getUsername())
                    .rolePreset(preset)
                    .permissions(normalized)
                    .effectivePermissions(effective)
                    .allowedCategoryIds(allowedCats)
                    .build());
        }
        return result;
    }

    @Override
    public BudgetFullDto enrichBudgetFullDto(
            BudgetFullDto dto,
            Budget budget,
            User currentUser) {
        if (dto == null || budget == null) {
            return dto;
        }
        dto.setParticipants(this.getParticipantsWithPermissions(budget));
        if (currentUser != null) {
            dto.setCurrentUserAccess(this.getUserAccess(currentUser.getId(), budget).orElse(null));
        }
        return dto;
    }

    @Override
    public BudgetSimpleDto enrichBudgetSimpleDto(
            BudgetSimpleDto dto,
            Budget budget,
            User currentUser) {
        if (dto == null || budget == null) {
            return dto;
        }
        if (currentUser != null) {
            dto.setCurrentUserAccess(this.getUserAccess(currentUser.getId(), budget).orElse(null));
        }
        return dto;
    }

    private boolean isParticipant(Long userId, Long budgetId) {
        final Specification<Budget> spec = BudgetSpecifications.idEquals(budgetId)
                .and(BudgetSpecifications.containsParticipant(userId));
        return this.budgetRepository.exists(spec);
    }

    private Set<TransactionType> computeAllowedTransactionTypes(
            Set<BudgetPermission> effectivePermissions) {
        final boolean canExpense = effectivePermissions.contains(
                BudgetPermission.CREATE_EXPENSE_TRANSACTION);
        final boolean canIncome = effectivePermissions.contains(
                BudgetPermission.CREATE_INCOME_TRANSACTION);

        if (canExpense && canIncome) {
            return EnumSet.of(TransactionType.EXPENSE, TransactionType.INCOME);
        }
        if (canExpense) {
            return EnumSet.of(TransactionType.EXPENSE);
        }
        if (canIncome) {
            return EnumSet.of(TransactionType.INCOME);
        }

        final boolean canMutateWithoutCreate = effectivePermissions.contains(
                BudgetPermission.EDIT_OWN_TRANSACTIONS)
                || effectivePermissions.contains(BudgetPermission.DELETE_OWN_TRANSACTIONS)
                || effectivePermissions.contains(BudgetPermission.EXECUTE_RECURRING_TRANSACTIONS);

        if (canMutateWithoutCreate) {
            return EnumSet.of(TransactionType.EXPENSE, TransactionType.INCOME);
        }

        return EnumSet.noneOf(TransactionType.class);
    }

    private void requireTransactionTypeAllowedForMutation(
            BudgetAccessDto access,
            TransactionType type) {
        if (access.isOwner() || type == null) {
            return;
        }
        final Set<BudgetPermission> effective = access.getEffectivePermissions();
        final boolean canExpense = effective.contains(BudgetPermission.CREATE_EXPENSE_TRANSACTION);
        final boolean canIncome = effective.contains(BudgetPermission.CREATE_INCOME_TRANSACTION);

        // If user is restricted to only one transaction type via CREATE_EXPENSE or CREATE_INCOME
        if (canExpense && !canIncome && type != TransactionType.EXPENSE) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0025,
                    "You are restricted to EXPENSE transactions only"
            );
        }
        if (canIncome && !canExpense && type != TransactionType.INCOME) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0025,
                    "You are restricted to INCOME transactions only"
            );
        }
    }

    private void requireCategoryAllowed(BudgetAccessDto access, Long categoryId) {
        if (access.isOwner()) {
            return;
        }
        final Set<Long> allowedCategories = access.getAllowedCategoryIds();
        if (allowedCategories != null && !allowedCategories.isEmpty()) {
            if (categoryId == null || !allowedCategories.contains(categoryId)) {
                throw ApiException.with(
                        ApiErrorCode.ERR_0025,
                        "Category is outside your permitted categories"
                );
            }
        }
    }

    private void validateTargetNotOwner(Budget budget, Long targetUserId) {
        if (Objects.equals(budget.getOwnerId(), targetUserId)) {
            throw ApiException.with(ApiErrorCode.ERR_0027, "Owner permissions cannot be modified");
        }
    }

    private void validateCategoriesBelongToBudget(Long budgetId, Set<Long> allowedCategoryIds) {
        if (allowedCategoryIds == null || allowedCategoryIds.isEmpty()) {
            return;
        }
        final Set<Long> cleaned = allowedCategoryIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (cleaned.isEmpty()) {
            return;
        }

        final long matchingCount = this.categoryRepository.countByBudgetIdAndIdIn(
                budgetId,
                cleaned
        );
        if (matchingCount != cleaned.size()) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0027,
                    "One or more allowed categories do not belong to this budget"
            );
        }
    }

    private void enforceAntiEscalationForRequestedGrant(
            User actor,
            BudgetAccessDto actorAccess,
            Long targetUserId,
            Set<BudgetPermission> requestedPermissions,
            Set<Long> requestedCategoryIds) {
        if (actorAccess.isOwner()) {
            return;
        }

        if (Objects.equals(actor.getId(), targetUserId)) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0025,
                    "Participants cannot modify their own permissions"
            );
        }

        if (BudgetPermission.MANAGE_PARTICIPANTS.isContainedIn(requestedPermissions)) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0025,
                    "Only the budget owner can grant MANAGE_PARTICIPANTS"
            );
        }

        for (BudgetPermission requested : requestedPermissions) {
            if (!requested.isContainedIn(actorAccess.getPermissions())) {
                throw ApiException.with(
                        ApiErrorCode.ERR_0025,
                        String.format("Cannot grant permission you do not hold: %s",
                                requested.name())
                );
            }
        }

        final Set<Long> actorCategories = actorAccess.getAllowedCategoryIds();
        if (actorCategories != null && !actorCategories.isEmpty()) {
            if (requestedCategoryIds == null
                    || requestedCategoryIds.isEmpty()
                    || !actorCategories.containsAll(requestedCategoryIds)) {
                throw ApiException.with(
                        ApiErrorCode.ERR_0025,
                        "Cannot grant category access outside your own permitted categories"
                );
            }
        }
    }

    private void enforceCanManageExistingTarget(
            User actor,
            BudgetAccessDto actorAccess,
            Budget budget,
            Long targetUserId) {
        if (Objects.equals(actor.getId(), targetUserId)) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0025,
                    "Participants cannot modify or remove themselves"
            );
        }

        final Optional<BudgetAccessDto> targetAccessOpt = this.getUserAccess(targetUserId, budget);
        if (targetAccessOpt.isEmpty()) {
            return;
        }

        final BudgetAccessDto targetAccess = targetAccessOpt.get();

        if (targetAccess.getEffectivePermissions().contains(BudgetPermission.MANAGE_PARTICIPANTS)) {
            throw ApiException.with(
                    ApiErrorCode.ERR_0025,
                    "Only the budget owner can modify or remove a participant with MANAGE_PARTICIPANTS"
            );
        }

        for (BudgetPermission targetPerm : targetAccess.getEffectivePermissions()) {
            if (!actorAccess.getEffectivePermissions().contains(targetPerm)) {
                throw ApiException.with(
                        ApiErrorCode.ERR_0025,
                        "Cannot modify or remove a participant with broader permissions than yours"
                );
            }
        }

        final Set<Long> actorCategories = actorAccess.getAllowedCategoryIds();
        if (actorCategories != null && !actorCategories.isEmpty()) {
            final Set<Long> targetCategories = targetAccess.getAllowedCategoryIds();
            if (targetCategories == null
                    || targetCategories.isEmpty()
                    || !actorCategories.containsAll(targetCategories)) {
                throw ApiException.with(
                        ApiErrorCode.ERR_0025,
                        "Cannot modify or remove a participant with broader category access than yours"
                );
            }
        }
    }
}
