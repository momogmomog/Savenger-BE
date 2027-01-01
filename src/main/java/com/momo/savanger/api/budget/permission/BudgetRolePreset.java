package com.momo.savanger.api.budget.permission;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import lombok.Getter;

@Getter
public enum BudgetRolePreset {

    OWNER(
            "Owner",
            "Budget creator with full, unrestricted control.",
            false,
            EnumSet.of(BudgetPermission.OWNER)
    ),
    VIEWER(
            "Viewer (FYI)",
            "Read-only access to budget balance, transactions, and analytics.",
            true,
            EnumSet.of(BudgetPermission.VIEW_BUDGET)
    ),
    EXPENSE_CONTRIBUTOR(
            "Expense Contributor",
            "Can view budget and create, edit, or delete own expense transactions.",
            true,
            EnumSet.of(
                    BudgetPermission.VIEW_BUDGET,
                    BudgetPermission.CREATE_EXPENSE_TRANSACTION,
                    BudgetPermission.EDIT_OWN_TRANSACTIONS,
                    BudgetPermission.DELETE_OWN_TRANSACTIONS
            )
    ),
    CONTRIBUTOR(
            "Contributor",
            "Can view budget, add expenses/incomes, manage own transactions, and execute recurring/prepayment bills.",
            true,
            EnumSet.of(
                    BudgetPermission.VIEW_BUDGET,
                    BudgetPermission.CREATE_TRANSACTION,
                    BudgetPermission.EDIT_OWN_TRANSACTIONS,
                    BudgetPermission.DELETE_OWN_TRANSACTIONS,
                    BudgetPermission.EXECUTE_RECURRING_TRANSACTIONS,
                    BudgetPermission.PAY_PREPAYMENTS
            )
    ),
    MANAGER(
            "Manager",
            "Full operational control over budget settings, categories, tags, revisions, transactions, debts, transfers, and participants.",
            true,
            EnumSet.of(
                    BudgetPermission.VIEW_BUDGET,
                    BudgetPermission.EDIT_BUDGET,
                    BudgetPermission.MANAGE_PARTICIPANTS,
                    BudgetPermission.PERFORM_REVISION,
                    BudgetPermission.MANAGE_CATEGORIES,
                    BudgetPermission.MANAGE_TAGS,
                    BudgetPermission.MANAGE_PREPAYMENTS,
                    BudgetPermission.MANAGE_RECURRING_TRANSACTIONS,
                    BudgetPermission.MANAGE_DEBTS,
                    BudgetPermission.MANAGE_TRANSFERS,
                    BudgetPermission.TRANSACTIONS_OG
            )
    ),
    CUSTOM(
            "Custom",
            "Tailored combination of permissions or category restrictions.",
            false,
            EnumSet.noneOf(BudgetPermission.class)
    );

    private final String label;
    private final String description;
    private final boolean assignable;
    private final Set<BudgetPermission> permissions;

    BudgetRolePreset(
            String label,
            String description,
            boolean assignable,
            Set<BudgetPermission> permissions) {
        this.label = label;
        this.description = description;
        this.assignable = assignable;
        this.permissions = Set.copyOf(permissions);
    }

    public static BudgetRolePreset resolvePreset(
            boolean isOwner,
            Collection<BudgetPermission> effectivePermissions,
            Collection<Long> allowedCategoryIds) {
        if (isOwner) {
            return OWNER;
        }

        if (allowedCategoryIds != null && !allowedCategoryIds.isEmpty()) {
            return CUSTOM;
        }

        final Set<BudgetPermission> actualEffective = BudgetPermission.expandEffectivePermissions(
                effectivePermissions
        );

        for (BudgetRolePreset preset : BudgetRolePreset.values()) {
            if (!preset.assignable) {
                continue;
            }
            final Set<BudgetPermission> presetEffective = BudgetPermission.expandEffectivePermissions(
                    preset.permissions
            );
            if (presetEffective.equals(actualEffective)) {
                return preset;
            }
        }

        return CUSTOM;
    }
}
