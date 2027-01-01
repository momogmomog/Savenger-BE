package com.momo.savanger.api.budget.permission;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import lombok.Getter;

/**
 * Hierarchical budget-scoped permissions.
 *
 * <p>Each permission optionally references a superior {@link #parent} permission. Holding any
 * parent permission automatically grants all of its descendants (checked via
 * {@link #isContainedIn(Collection)}). {@link #OWNER} sits at the root of the tree and is
 * implicitly held by {@code budget.ownerId}; it can never be assigned to a participant.
 */
@Getter
public enum BudgetPermission {

    /**
     * Implicit permission for the budget owner. Grants every permission in the hierarchy. Cannot be
     * assigned to participants.
     */
    OWNER(null, "OWNER", "Budget Owner", "Full control over the budget, settings, and participants."),

    /**
     * Baseline read-only access for any participant (FYI access).
     */
    VIEW_BUDGET(OWNER, "GENERAL", "View Budget", "View budget balance, statistics, analytics, and history."),

    /**
     * Edit budget configuration (name, cap, balance, active status, recurrence, auto-revise).
     */
    EDIT_BUDGET(OWNER, "BUDGET", "Edit Budget Settings", "Modify budget name, balance, cap, active state, and recurrence."),

    /**
     * Manage participants and their permissions (subject to anti-escalation rules for non-owners).
     */
    MANAGE_PARTICIPANTS(OWNER, "BUDGET", "Manage Participants", "Add, update, and remove budget participants within own permission scope."),

    /**
     * Perform budget revisions and close the current cycle.
     */
    PERFORM_REVISION(OWNER, "BUDGET", "Perform Revisions", "Create revisions to close cycles and adjust balances."),

    /**
     * Create and edit categories in the budget.
     */
    MANAGE_CATEGORIES(OWNER, "STRUCTURE", "Manage Categories", "Create and edit budget categories."),

    /**
     * Create and edit tags in the budget.
     */
    MANAGE_TAGS(OWNER, "STRUCTURE", "Manage Tags", "Create and edit budget tags."),

    /**
     * Create and edit prepayments (and pay installments).
     */
    MANAGE_PREPAYMENTS(OWNER, "AUTOMATION", "Manage Prepayments", "Create, edit, and pay prepayments."),

    /**
     * Pay existing prepayment installments.
     */
    PAY_PREPAYMENTS(MANAGE_PREPAYMENTS, "AUTOMATION", "Pay Prepayments", "Pay installments on existing prepayments."),

    /**
     * Create and edit recurring transactions (and execute them).
     */
    MANAGE_RECURRING_TRANSACTIONS(OWNER, "AUTOMATION", "Manage Recurring Transactions", "Create, edit, and execute recurring transactions."),

    /**
     * Execute existing recurring transactions.
     */
    EXECUTE_RECURRING_TRANSACTIONS(MANAGE_RECURRING_TRANSACTIONS, "AUTOMATION", "Execute Recurring Transactions", "Execute existing recurring transactions."),

    /**
     * Create and pay debts involving this budget (requires permission on both budgets).
     */
    MANAGE_DEBTS(OWNER, "CROSS_BUDGET", "Manage Debts", "Create and repay debts involving this budget."),

    /**
     * Repay existing debts involving this budget (requires permission on both budgets).
     */
    PAY_DEBTS(MANAGE_DEBTS, "CROSS_BUDGET", "Pay Debts", "Repay existing debts involving this budget."),

    /**
     * Create/disable transfer links, execute and revert transfers (requires permission on both budgets).
     */
    MANAGE_TRANSFERS(OWNER, "CROSS_BUDGET", "Manage Transfers", "Create/disable transfer links, execute and revert transfers."),

    /**
     * Execute transfer transactions on existing transfer links (requires permission on both budgets).
     */
    EXECUTE_TRANSFERS(MANAGE_TRANSFERS, "CROSS_BUDGET", "Execute Transfers", "Execute transfers on existing transfer links."),

    /**
     * Full transaction control: create, edit, and delete any non-system transaction.
     */
    TRANSACTIONS_OG(OWNER, "TRANSACTIONS", "All Transactions", "Create, edit, and delete any non-system transaction."),

    /**
     * Create both expense and income transactions.
     */
    CREATE_TRANSACTION(TRANSACTIONS_OG, "TRANSACTIONS", "Create Transactions", "Create both expense and income transactions."),

    /**
     * Create expense transactions only.
     */
    CREATE_EXPENSE_TRANSACTION(CREATE_TRANSACTION, "TRANSACTIONS", "Create Expenses", "Create expense transactions."),

    /**
     * Create income transactions only.
     */
    CREATE_INCOME_TRANSACTION(CREATE_TRANSACTION, "TRANSACTIONS", "Create Incomes", "Create income transactions."),

    /**
     * Edit any non-system transaction in the budget.
     */
    EDIT_ANY_TRANSACTIONS(TRANSACTIONS_OG, "TRANSACTIONS", "Edit Any Transaction", "Edit any non-system transaction in the budget."),

    /**
     * Edit only transactions created by the current user.
     */
    EDIT_OWN_TRANSACTIONS(EDIT_ANY_TRANSACTIONS, "TRANSACTIONS", "Edit Own Transactions", "Edit transactions you created."),

    /**
     * Delete any non-system transaction in the budget.
     */
    DELETE_ANY_TRANSACTIONS(TRANSACTIONS_OG, "TRANSACTIONS", "Delete Any Transaction", "Delete any non-system transaction in the budget."),

    /**
     * Delete only transactions created by the current user.
     */
    DELETE_OWN_TRANSACTIONS(DELETE_ANY_TRANSACTIONS, "TRANSACTIONS", "Delete Own Transactions", "Delete transactions you created.");

    private final BudgetPermission parent;
    private final String group;
    private final String label;
    private final String description;

    BudgetPermission(BudgetPermission parent, String group, String label, String description) {
        this.parent = parent;
        this.group = group;
        this.label = label;
        this.description = description;
    }

    public boolean isAssignable() {
        return this != OWNER;
    }

    /**
     * Checks if this permission (or any of its superior parents) is present in the available
     * permissions collection.
     */
    public boolean isContainedIn(Collection<BudgetPermission> availablePermissions) {
        if (availablePermissions == null || availablePermissions.isEmpty()) {
            return false;
        }

        BudgetPermission current = this;
        while (current != null) {
            if (availablePermissions.contains(current)) {
                return true;
            }
            current = current.parent;
        }

        return false;
    }

    /**
     * Expands a granted permission set into all effective permissions implied by the hierarchy.
     */
    public static Set<BudgetPermission> expandEffectivePermissions(
            Collection<BudgetPermission> grantedPermissions) {
        final EnumSet<BudgetPermission> effective = EnumSet.noneOf(BudgetPermission.class);
        if (grantedPermissions == null || grantedPermissions.isEmpty()) {
            return effective;
        }

        for (BudgetPermission candidate : BudgetPermission.values()) {
            if (candidate.isContainedIn(grantedPermissions)) {
                effective.add(candidate);
            }
        }

        return effective;
    }

    /**
     * Normalizes a participant's requested permissions for storage:
     * ensures {@link #VIEW_BUDGET} is always present and strips any {@code null} elements.
     */
    public static Set<BudgetPermission> normalizeParticipantPermissions(
            Collection<BudgetPermission> requestedPermissions) {
        final EnumSet<BudgetPermission> normalized = EnumSet.of(VIEW_BUDGET);
        if (requestedPermissions != null) {
            for (BudgetPermission permission : requestedPermissions) {
                if (permission != null && permission.isAssignable()) {
                    normalized.add(permission);
                }
            }
        }
        return normalized;
    }
}
