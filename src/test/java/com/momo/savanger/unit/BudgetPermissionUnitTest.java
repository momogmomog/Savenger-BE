package com.momo.savanger.unit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.BudgetRepository;
import com.momo.savanger.api.budget.permission.BudgetParticipantAllowedCategory;
import com.momo.savanger.api.budget.permission.BudgetParticipantAllowedCategoryRepository;
import com.momo.savanger.api.budget.permission.BudgetParticipantPermission;
import com.momo.savanger.api.budget.permission.BudgetParticipantPermissionRepository;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionServiceImpl;
import com.momo.savanger.api.budget.permission.BudgetRolePreset;
import com.momo.savanger.api.budget.permission.dto.BudgetAccessDto;
import com.momo.savanger.api.budget.permission.dto.PermissionMetadataDto;
import com.momo.savanger.api.category.CategoryRepository;
import com.momo.savanger.api.transaction.Transaction;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.recurring.RecurringTransaction;
import com.momo.savanger.api.user.User;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.util.AssertUtil;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
public class BudgetPermissionUnitTest {

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private BudgetParticipantPermissionRepository permissionRepository;

    @Mock
    private BudgetParticipantAllowedCategoryRepository allowedCategoryRepository;

    @InjectMocks
    private BudgetPermissionServiceImpl service;

    private User owner;
    private User participant;
    private User outsider;
    private Budget activeBudget;
    private Budget inactiveBudget;

    @BeforeEach
    void setUp() {
        this.owner = new User();
        this.owner.setId(1L);
        this.owner.setUsername("owner");

        this.participant = new User();
        this.participant.setId(2L);
        this.participant.setUsername("participant");

        this.outsider = new User();
        this.outsider.setId(3L);
        this.outsider.setUsername("outsider");

        this.activeBudget = new Budget();
        this.activeBudget.setId(100L);
        this.activeBudget.setOwnerId(1L);
        this.activeBudget.setActive(true);

        this.inactiveBudget = new Budget();
        this.inactiveBudget.setId(101L);
        this.inactiveBudget.setOwnerId(1L);
        this.inactiveBudget.setActive(false);
    }

    // ==================== BudgetPermission Hierarchy Tests ====================

    @Test
    void testHierarchy_ownerGrantsEveryPermission() {
        final Set<BudgetPermission> ownerSet = Set.of(BudgetPermission.OWNER);
        for (BudgetPermission perm : BudgetPermission.values()) {
            assertTrue(
                    perm.isContainedIn(ownerSet),
                    "OWNER should implicitly grant " + perm.name()
            );
        }
        assertFalse(BudgetPermission.OWNER.isAssignable());
        for (BudgetPermission perm : BudgetPermission.values()) {
            if (perm != BudgetPermission.OWNER) {
                assertTrue(perm.isAssignable(), perm.name() + " should be assignable");
            }
        }
    }

    @Test
    void testHierarchy_domainParentChildRelationships() {
        assertTrue(BudgetPermission.PAY_PREPAYMENTS.isContainedIn(
                Set.of(BudgetPermission.MANAGE_PREPAYMENTS)));
        assertFalse(BudgetPermission.MANAGE_PREPAYMENTS.isContainedIn(
                Set.of(BudgetPermission.PAY_PREPAYMENTS)));

        assertTrue(BudgetPermission.EXECUTE_RECURRING_TRANSACTIONS.isContainedIn(
                Set.of(BudgetPermission.MANAGE_RECURRING_TRANSACTIONS)));
        assertFalse(BudgetPermission.MANAGE_RECURRING_TRANSACTIONS.isContainedIn(
                Set.of(BudgetPermission.EXECUTE_RECURRING_TRANSACTIONS)));

        assertTrue(BudgetPermission.PAY_DEBTS.isContainedIn(Set.of(BudgetPermission.MANAGE_DEBTS)));
        assertFalse(BudgetPermission.MANAGE_DEBTS.isContainedIn(Set.of(BudgetPermission.PAY_DEBTS)));

        assertTrue(BudgetPermission.EXECUTE_TRANSFERS.isContainedIn(
                Set.of(BudgetPermission.MANAGE_TRANSFERS)));
        assertFalse(BudgetPermission.MANAGE_TRANSFERS.isContainedIn(
                Set.of(BudgetPermission.EXECUTE_TRANSFERS)));

        assertTrue(BudgetPermission.CREATE_EXPENSE_TRANSACTION.isContainedIn(
                Set.of(BudgetPermission.CREATE_TRANSACTION)));
        assertTrue(BudgetPermission.CREATE_INCOME_TRANSACTION.isContainedIn(
                Set.of(BudgetPermission.CREATE_TRANSACTION)));
        assertTrue(BudgetPermission.CREATE_EXPENSE_TRANSACTION.isContainedIn(
                Set.of(BudgetPermission.TRANSACTIONS_OG)));
        assertTrue(BudgetPermission.EDIT_OWN_TRANSACTIONS.isContainedIn(
                Set.of(BudgetPermission.EDIT_ANY_TRANSACTIONS)));
        assertTrue(BudgetPermission.EDIT_OWN_TRANSACTIONS.isContainedIn(
                Set.of(BudgetPermission.TRANSACTIONS_OG)));
        assertTrue(BudgetPermission.DELETE_OWN_TRANSACTIONS.isContainedIn(
                Set.of(BudgetPermission.DELETE_ANY_TRANSACTIONS)));
        assertTrue(BudgetPermission.DELETE_OWN_TRANSACTIONS.isContainedIn(
                Set.of(BudgetPermission.TRANSACTIONS_OG)));
        assertFalse(BudgetPermission.EDIT_ANY_TRANSACTIONS.isContainedIn(
                Set.of(BudgetPermission.EDIT_OWN_TRANSACTIONS)));
        assertFalse(BudgetPermission.DELETE_ANY_TRANSACTIONS.isContainedIn(
                Set.of(BudgetPermission.DELETE_OWN_TRANSACTIONS)));
        assertFalse(BudgetPermission.VIEW_BUDGET.isContainedIn(List.of()));
        assertFalse(BudgetPermission.VIEW_BUDGET.isContainedIn(null));
    }

    @Test
    void testNormalizeAndExpandPermissions() {
        final Set<BudgetPermission> normalized = BudgetPermission.normalizeParticipantPermissions(
                List.of(BudgetPermission.OWNER, BudgetPermission.CREATE_EXPENSE_TRANSACTION)
        );
        assertFalse(normalized.contains(BudgetPermission.OWNER));
        assertTrue(normalized.contains(BudgetPermission.VIEW_BUDGET));
        assertTrue(normalized.contains(BudgetPermission.CREATE_EXPENSE_TRANSACTION));

        final Set<BudgetPermission> expanded = BudgetPermission.expandEffectivePermissions(
                Set.of(BudgetPermission.TRANSACTIONS_OG, BudgetPermission.VIEW_BUDGET)
        );
        assertTrue(expanded.contains(BudgetPermission.CREATE_TRANSACTION));
        assertTrue(expanded.contains(BudgetPermission.CREATE_EXPENSE_TRANSACTION));
        assertTrue(expanded.contains(BudgetPermission.CREATE_INCOME_TRANSACTION));
        assertTrue(expanded.contains(BudgetPermission.EDIT_ANY_TRANSACTIONS));
        assertTrue(expanded.contains(BudgetPermission.EDIT_OWN_TRANSACTIONS));
        assertTrue(expanded.contains(BudgetPermission.DELETE_ANY_TRANSACTIONS));
        assertTrue(expanded.contains(BudgetPermission.DELETE_OWN_TRANSACTIONS));
        assertFalse(expanded.contains(BudgetPermission.EDIT_BUDGET));
    }

    // ==================== BudgetRolePreset Tests ====================

    @Test
    void testResolvePreset_allPresetsAndCustom() {
        assertEquals(BudgetRolePreset.OWNER,
                BudgetRolePreset.resolvePreset(true, Set.of(BudgetPermission.OWNER), Set.of()));
        assertEquals(BudgetRolePreset.VIEWER,
                BudgetRolePreset.resolvePreset(false, Set.of(BudgetPermission.VIEW_BUDGET), Set.of()));
        assertEquals(BudgetRolePreset.EXPENSE_CONTRIBUTOR,
                BudgetRolePreset.resolvePreset(false,
                        BudgetRolePreset.EXPENSE_CONTRIBUTOR.getPermissions(), Set.of()));
        assertEquals(BudgetRolePreset.CONTRIBUTOR,
                BudgetRolePreset.resolvePreset(false,
                        BudgetRolePreset.CONTRIBUTOR.getPermissions(), Set.of()));
        assertEquals(BudgetRolePreset.MANAGER,
                BudgetRolePreset.resolvePreset(false,
                        BudgetRolePreset.MANAGER.getPermissions(), Set.of()));

        // Adding any category restriction forces CUSTOM
        assertEquals(BudgetRolePreset.CUSTOM,
                BudgetRolePreset.resolvePreset(false,
                        BudgetRolePreset.EXPENSE_CONTRIBUTOR.getPermissions(), Set.of(10L)));

        // Non-matching permission mix resolves to CUSTOM
        assertEquals(BudgetRolePreset.CUSTOM,
                BudgetRolePreset.resolvePreset(false,
                        Set.of(BudgetPermission.VIEW_BUDGET, BudgetPermission.MANAGE_TAGS),
                        Set.of()));
    }

    // ==================== Metadata & Requested Permissions ====================

    @Test
    void testGetMetadata() {
        final PermissionMetadataDto metadata = this.service.getMetadata();
        assertEquals(BudgetPermission.values().length, metadata.getPermissions().size());
        assertEquals(BudgetRolePreset.values().length, metadata.getPresets().size());
    }

    @Test
    void testResolveRequestedPermissions() {
        AssertUtil.assertApiException(ApiErrorCode.ERR_0027,
                () -> this.service.resolveRequestedPermissions(BudgetRolePreset.OWNER, null));
        AssertUtil.assertApiException(ApiErrorCode.ERR_0027,
                () -> this.service.resolveRequestedPermissions(null, Set.of(BudgetPermission.OWNER)));

        // Explicit permissions take precedence and always include VIEW_BUDGET
        final Set<BudgetPermission> explicit = this.service.resolveRequestedPermissions(
                BudgetRolePreset.VIEWER,
                Set.of(BudgetPermission.MANAGE_TAGS)
        );
        assertEquals(EnumSet.of(BudgetPermission.VIEW_BUDGET, BudgetPermission.MANAGE_TAGS), explicit);

        // Preset expands when permissions is null/empty
        final Set<BudgetPermission> fromPreset = this.service.resolveRequestedPermissions(
                BudgetRolePreset.EXPENSE_CONTRIBUTOR,
                null
        );
        assertEquals(BudgetRolePreset.EXPENSE_CONTRIBUTOR.getPermissions(), fromPreset);

        // Default fallback is VIEW_BUDGET
        final Set<BudgetPermission> fallback = this.service.resolveRequestedPermissions(null, null);
        assertEquals(EnumSet.of(BudgetPermission.VIEW_BUDGET), fallback);
    }

    // ==================== Core Access & Require Permission ====================

    @Test
    void testGetUserAccess_ownerParticipantAndOutsider() {
        final Optional<BudgetAccessDto> ownerAccess = this.service.getUserAccess(1L, this.activeBudget);
        assertTrue(ownerAccess.isPresent());
        assertTrue(ownerAccess.get().isOwner());
        assertEquals(BudgetRolePreset.OWNER, ownerAccess.get().getRolePreset());
        assertEquals(EnumSet.allOf(BudgetPermission.class), ownerAccess.get().getEffectivePermissions());

        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(true);
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 2L)).thenReturn(List.of());
        when(this.allowedCategoryRepository.findByBudgetIdAndUserId(100L, 2L)).thenReturn(List.of());

        final Optional<BudgetAccessDto> viewerAccess = this.service.getUserAccess(2L, this.activeBudget);
        assertTrue(viewerAccess.isPresent());
        assertFalse(viewerAccess.get().isOwner());
        assertEquals(BudgetRolePreset.VIEWER, viewerAccess.get().getRolePreset());
        assertEquals(Set.of(BudgetPermission.VIEW_BUDGET), viewerAccess.get().getEffectivePermissions());
        assertTrue(viewerAccess.get().getAllowedTransactionTypes().isEmpty());

        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(false);
        assertTrue(this.service.getUserAccess(3L, this.activeBudget).isEmpty());
    }

    @Test
    void testRequirePermission_notFoundForbiddenAndInactive() {
        when(this.budgetRepository.findById(999L)).thenReturn(Optional.empty());
        AssertUtil.assertApiException(ApiErrorCode.ERR_0004,
                () -> this.service.requirePermission(this.owner, 999L, BudgetPermission.VIEW_BUDGET));

        when(this.budgetRepository.findById(100L)).thenReturn(Optional.of(this.activeBudget));
        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(false);
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requirePermission(this.outsider, 100L, BudgetPermission.VIEW_BUDGET));

        // Inactive budget with onlyEnabled=true throws ERR_0028; onlyEnabled=false passes for owner
        when(this.budgetRepository.findById(101L)).thenReturn(Optional.of(this.inactiveBudget));
        AssertUtil.assertApiException(ApiErrorCode.ERR_0028,
                () -> this.service.requirePermission(this.owner, 101L, BudgetPermission.VIEW_BUDGET, true));
        assertDoesNotThrow(
                () -> this.service.requirePermission(this.owner, 101L, BudgetPermission.EDIT_BUDGET, false));

        // Participant without MANAGE_CATEGORIES gets ERR_0025
        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(true);
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(new BudgetParticipantPermission(100L, 2L, BudgetPermission.VIEW_BUDGET)));
        when(this.allowedCategoryRepository.findByBudgetIdAndUserId(100L, 2L)).thenReturn(List.of());
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requirePermission(this.participant, 100L, BudgetPermission.MANAGE_CATEGORIES));
    }

    // ==================== Transaction Scope & Integrity Guards ====================

    @Test
    void testRequireCanCreateTransaction_typeAndCategoryRestrictions() {
        when(this.budgetRepository.findById(100L)).thenReturn(Optional.of(this.activeBudget));
        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(true);
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(new BudgetParticipantPermission(100L, 2L,
                        BudgetPermission.CREATE_EXPENSE_TRANSACTION)));
        when(this.allowedCategoryRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(new BudgetParticipantAllowedCategory(100L, 2L, 10L)));

        // Allowed EXPENSE in allowed category 10
        assertDoesNotThrow(() -> this.service.requireCanCreateTransaction(
                this.participant, 100L, TransactionType.EXPENSE, 10L));

        // Blocked INCOME
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanCreateTransaction(
                        this.participant, 100L, TransactionType.INCOME, 10L));

        // Blocked category 20
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanCreateTransaction(
                        this.participant, 100L, TransactionType.EXPENSE, 20L));

        // Blocked COMPENSATE even for owner
        AssertUtil.assertApiException(ApiErrorCode.ERR_0026,
                () -> this.service.requireCanCreateTransaction(
                        this.owner, 100L, TransactionType.COMPENSATE, 10L));
    }

    @Test
    void testRequireCanEditTransaction_ownVsAny_scopes_andSystemLocks() {
        when(this.budgetRepository.findById(100L)).thenReturn(Optional.of(this.activeBudget));
        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(true);
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(
                        new BudgetParticipantPermission(100L, 2L, BudgetPermission.CREATE_EXPENSE_TRANSACTION),
                        new BudgetParticipantPermission(100L, 2L, BudgetPermission.EDIT_OWN_TRANSACTIONS)
                ));
        when(this.allowedCategoryRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(new BudgetParticipantAllowedCategory(100L, 2L, 10L)));

        final Transaction ownExpense = new Transaction();
        ownExpense.setBudgetId(100L);
        ownExpense.setUserId(2L);
        ownExpense.setType(TransactionType.EXPENSE);
        ownExpense.setCategoryId(10L);

        // Valid edit of own expense within allowed category
        assertDoesNotThrow(() -> this.service.requireCanEditTransaction(
                this.participant, ownExpense, 100L, TransactionType.EXPENSE, 10L));

        // Changing budgetId throws ERR_0024
        AssertUtil.assertApiException(ApiErrorCode.ERR_0024,
                () -> this.service.requireCanEditTransaction(
                        this.participant, ownExpense, 200L, TransactionType.EXPENSE, 10L));

        // Flipping type to INCOME blocked for expense-only user
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanEditTransaction(
                        this.participant, ownExpense, 100L, TransactionType.INCOME, 10L));

        // Moving to disallowed category 20 blocked
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanEditTransaction(
                        this.participant, ownExpense, 100L, TransactionType.EXPENSE, 20L));

        // Editing someone else's transaction blocked for EDIT_OWN
        final Transaction ownerTx = new Transaction();
        ownerTx.setBudgetId(100L);
        ownerTx.setUserId(1L);
        ownerTx.setType(TransactionType.EXPENSE);
        ownerTx.setCategoryId(10L);
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanEditTransaction(
                        this.participant, ownerTx, 100L, TransactionType.EXPENSE, 10L));

        // System locks block even the OWNER
        ownerTx.setRevisionId(5L);
        AssertUtil.assertApiException(ApiErrorCode.ERR_0026,
                () -> this.service.requireCanEditTransaction(
                        this.owner, ownerTx, 100L, TransactionType.EXPENSE, 10L));

        ownerTx.setRevisionId(null);
        ownerTx.setDebtId(7L);
        AssertUtil.assertApiException(ApiErrorCode.ERR_0026,
                () -> this.service.requireCanEditTransaction(
                        this.owner, ownerTx, 100L, TransactionType.EXPENSE, 10L));

        ownerTx.setDebtId(null);
        ownerTx.setPrepaymentId(8L);
        AssertUtil.assertApiException(ApiErrorCode.ERR_0026,
                () -> this.service.requireCanEditTransaction(
                        this.owner, ownerTx, 100L, TransactionType.EXPENSE, 10L));

        ownerTx.setPrepaymentId(null);
        ownerTx.setTransferTransactionId(9L);
        AssertUtil.assertApiException(ApiErrorCode.ERR_0026,
                () -> this.service.requireCanEditTransaction(
                        this.owner, ownerTx, 100L, TransactionType.EXPENSE, 10L));
    }

    @Test
    void testRequireCanDeleteTransaction_editDeleteAny_andSystemLocks() {
        when(this.budgetRepository.findById(100L)).thenReturn(Optional.of(this.activeBudget));
        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(true);
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(
                        new BudgetParticipantPermission(100L, 2L, BudgetPermission.DELETE_ANY_TRANSACTIONS)
                ));
        when(this.allowedCategoryRepository.findByBudgetIdAndUserId(100L, 2L)).thenReturn(List.of());

        final Transaction ownerTx = new Transaction();
        ownerTx.setBudgetId(100L);
        ownerTx.setUserId(1L);
        ownerTx.setType(TransactionType.INCOME);
        ownerTx.setCategoryId(10L);

        // Participant with DELETE_ANY can delete owner's non-system transaction
        assertDoesNotThrow(() -> this.service.requireCanDeleteTransaction(this.participant, ownerTx));

        // Compensate transaction blocked even for owner
        ownerTx.setType(TransactionType.COMPENSATE);
        AssertUtil.assertApiException(ApiErrorCode.ERR_0026,
                () -> this.service.requireCanDeleteTransaction(this.owner, ownerTx));
    }

    @Test
    void testRequireCanExecuteRecurringTransaction_respectsTypeAndCategoryScope() {
        when(this.budgetRepository.findById(100L)).thenReturn(Optional.of(this.activeBudget));
        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(true);
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(
                        new BudgetParticipantPermission(100L, 2L, BudgetPermission.EXECUTE_RECURRING_TRANSACTIONS),
                        new BudgetParticipantPermission(100L, 2L, BudgetPermission.CREATE_INCOME_TRANSACTION)
                ));
        when(this.allowedCategoryRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(new BudgetParticipantAllowedCategory(100L, 2L, 10L)));

        final RecurringTransaction rTx = new RecurringTransaction();
        rTx.setBudgetId(100L);
        rTx.setType(TransactionType.INCOME);
        rTx.setCategoryId(10L);

        assertDoesNotThrow(() -> this.service.requireCanExecuteRecurringTransaction(
                this.participant, rTx, TransactionType.INCOME, 10L));

        // Wrong type (EXPENSE for INCOME-only)
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanExecuteRecurringTransaction(
                        this.participant, rTx, TransactionType.EXPENSE, 10L));

        // Wrong category
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanExecuteRecurringTransaction(
                        this.participant, rTx, TransactionType.INCOME, 20L));
    }

    // ==================== Anti-Escalation Tests ====================

    @Test
    void testAntiEscalation_delegatedManagerCannotEscalateOrTouchSuperior() {
        when(this.budgetRepository.findById(100L)).thenReturn(Optional.of(this.activeBudget));
        when(this.budgetRepository.exists(any(Specification.class))).thenReturn(true);
        when(this.categoryRepository.countByBudgetIdAndIdIn(eq(100L), any())).thenReturn(1L);

        // Participant 2 is a delegated manager with CREATE_TRANSACTION + MANAGE_PARTICIPANTS, restricted to cat 10
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(
                        new BudgetParticipantPermission(100L, 2L, BudgetPermission.MANAGE_PARTICIPANTS),
                        new BudgetParticipantPermission(100L, 2L, BudgetPermission.CREATE_TRANSACTION)
                ));
        when(this.allowedCategoryRepository.findByBudgetIdAndUserId(100L, 2L))
                .thenReturn(List.of(new BudgetParticipantAllowedCategory(100L, 2L, 10L)));

        // Allowed: granting child permission CREATE_EXPENSE_TRANSACTION within own cat 10
        assertDoesNotThrow(() -> this.service.requireCanAssignParticipant(
                this.participant,
                this.activeBudget,
                3L,
                Set.of(BudgetPermission.VIEW_BUDGET, BudgetPermission.CREATE_EXPENSE_TRANSACTION),
                Set.of(10L)
        ));

        // Blocked: cannot grant MANAGE_PARTICIPANTS
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanAssignParticipant(
                        this.participant,
                        this.activeBudget,
                        3L,
                        Set.of(BudgetPermission.VIEW_BUDGET, BudgetPermission.MANAGE_PARTICIPANTS),
                        Set.of(10L)
                ));

        // Blocked: cannot grant permission they don't hold (EDIT_BUDGET)
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanAssignParticipant(
                        this.participant,
                        this.activeBudget,
                        3L,
                        Set.of(BudgetPermission.VIEW_BUDGET, BudgetPermission.EDIT_BUDGET),
                        Set.of(10L)
                ));

        // Blocked: cannot widen category restriction to unrestricted ([])
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanAssignParticipant(
                        this.participant,
                        this.activeBudget,
                        3L,
                        Set.of(BudgetPermission.VIEW_BUDGET, BudgetPermission.CREATE_EXPENSE_TRANSACTION),
                        Set.of()
                ));

        // Blocked: cannot grant category 20 outside own allowed categories
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanAssignParticipant(
                        this.participant,
                        this.activeBudget,
                        3L,
                        Set.of(BudgetPermission.VIEW_BUDGET, BudgetPermission.CREATE_EXPENSE_TRANSACTION),
                        Set.of(20L)
                ));

        // Blocked: cannot modify self
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanAssignParticipant(
                        this.participant,
                        this.activeBudget,
                        2L,
                        Set.of(BudgetPermission.VIEW_BUDGET),
                        Set.of(10L)
                ));

        // Blocked: cannot target owner
        AssertUtil.assertApiException(ApiErrorCode.ERR_0027,
                () -> this.service.requireCanAssignParticipant(
                        this.participant,
                        this.activeBudget,
                        1L,
                        Set.of(BudgetPermission.VIEW_BUDGET),
                        Set.of(10L)
                ));

        // Blocked: cannot update or remove target 3 who holds EDIT_BUDGET (broader than actor)
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 3L))
                .thenReturn(List.of(new BudgetParticipantPermission(100L, 3L, BudgetPermission.EDIT_BUDGET)));
        when(this.allowedCategoryRepository.findByBudgetIdAndUserId(100L, 3L))
                .thenReturn(List.of(new BudgetParticipantAllowedCategory(100L, 3L, 10L)));

        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanUpdateParticipant(
                        this.participant,
                        this.activeBudget,
                        3L,
                        Set.of(BudgetPermission.VIEW_BUDGET),
                        Set.of(10L)
                ));
        AssertUtil.assertApiException(ApiErrorCode.ERR_0025,
                () -> this.service.requireCanUnassignParticipant(
                        this.participant,
                        this.activeBudget,
                        3L
                ));

        // Allowed: updating/removing target 3 when target is a Viewer within cat 10
        when(this.permissionRepository.findByBudgetIdAndUserId(100L, 3L))
                .thenReturn(List.of(new BudgetParticipantPermission(100L, 3L, BudgetPermission.VIEW_BUDGET)));
        assertDoesNotThrow(() -> this.service.requireCanUpdateParticipant(
                this.participant,
                this.activeBudget,
                3L,
                Set.of(BudgetPermission.VIEW_BUDGET, BudgetPermission.CREATE_EXPENSE_TRANSACTION),
                Set.of(10L)
        ));
        assertDoesNotThrow(() -> this.service.requireCanUnassignParticipant(
                this.participant,
                this.activeBudget,
                3L
        ));
    }

    @Test
    void testValidateCategoriesFromAnotherBudgetRejected() {
        when(this.budgetRepository.findById(100L)).thenReturn(Optional.of(this.activeBudget));
        when(this.categoryRepository.countByBudgetIdAndIdIn(eq(100L), any())).thenReturn(0L);

        AssertUtil.assertApiException(ApiErrorCode.ERR_0027,
                () -> this.service.requireCanAssignParticipant(
                        this.owner,
                        this.activeBudget,
                        3L,
                        Set.of(BudgetPermission.VIEW_BUDGET),
                        Set.of(999L)
                ));
    }

    @Test
    void testDeleteParticipantPermissions() {
        this.service.deleteParticipantPermissions(100L, 2L);
        verify(this.permissionRepository).deleteByBudgetIdAndUserId(100L, 2L);
        verify(this.allowedCategoryRepository).deleteByBudgetIdAndUserId(100L, 2L);
    }
}
