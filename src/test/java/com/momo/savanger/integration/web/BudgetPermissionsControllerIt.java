package com.momo.savanger.integration.web;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.momo.savanger.api.budget.dto.UpdateBudgetDto;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.budget.permission.BudgetRolePreset;
import com.momo.savanger.api.budget.permission.dto.UpdateParticipantPermissionsDto;
import com.momo.savanger.api.category.Category;
import com.momo.savanger.api.category.CategoryRepository;
import com.momo.savanger.api.category.CreateCategoryDto;
import com.momo.savanger.api.category.UpdateCategoryDto;
import com.momo.savanger.api.debt.CreateDebtDto;
import com.momo.savanger.api.debt.DebtQuery;
import com.momo.savanger.api.debt.PayDebtDto;
import com.momo.savanger.api.revision.CreateRevisionDto;
import com.momo.savanger.api.tag.CreateTagDto;
import com.momo.savanger.api.transaction.Transaction;
import com.momo.savanger.api.transaction.TransactionRepository;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.dto.CreateTransactionDto;
import com.momo.savanger.api.transaction.dto.EditTransactionDto;
import com.momo.savanger.api.transaction.dto.TransactionSearchQuery;
import com.momo.savanger.api.transfer.dto.CreateTransferDto;
import com.momo.savanger.api.transfer.dto.TransferSearchQuery;
import com.momo.savanger.api.transfer.transferTransaction.CreateTransferTransactionDto;
import com.momo.savanger.api.util.PageQuery;
import com.momo.savanger.api.util.SortDirection;
import com.momo.savanger.api.util.SortQuery;
import com.momo.savanger.constants.Endpoints;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Sql("classpath:/sql/user-it-data.sql")
@Sql("classpath:/sql/budget-it-data.sql")
@Sql("classpath:/sql/budgets_participants-it-data.sql")
@Sql("classpath:/sql/category-it-data.sql")
@Sql("classpath:/sql/tag-it-data.sql")
@Sql("classpath:/sql/transaction-it-data.sql")
@Sql("classpath:/sql/transactions_tags-it-data.sql")
@Sql(value = "classpath:/sql/del-transactions_tags-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-revision-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-tag-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-category-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-budgets_participants-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-budget-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
public class BudgetPermissionsControllerIt extends BaseControllerIt {

    @Autowired
    private BudgetPermissionService budgetPermissionService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetMetadata_shouldReturnAllPermissionsAndPresets() throws Exception {
        super.getOK(Endpoints.PERMISSIONS_METADATA,
                jsonPath("$.permissions.length()", is(BudgetPermission.values().length)),
                jsonPath("$.presets.length()", is(BudgetRolePreset.values().length)),
                jsonPath("$.presets[?(@.preset == 'VIEWER')].assignable", hasItem(true)),
                jsonPath("$.presets[?(@.preset == 'OWNER')].assignable", hasItem(false))
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testViewerRole_canReadEverythingButBlockedOnAllMutations() throws Exception {
        // Viewer can read budget, stats, search transactions
        super.getOK("/budgets/1001",
                jsonPath("$.currentUserAccess.owner", is(false)),
                jsonPath("$.currentUserAccess.rolePreset", is("VIEWER")),
                jsonPath("$.currentUserAccess.effectivePermissions", containsInAnyOrder("VIEW_BUDGET"))
        );

        super.getOK("/budgets/1001/statistics",
                jsonPath("$.budget.currentUserAccess.rolePreset", is("VIEWER"))
        );

        final TransactionSearchQuery txQuery = new TransactionSearchQuery();
        txQuery.setBudgetId(1001L);
        txQuery.setPage(new PageQuery(0, 10));
        txQuery.setSort(new SortQuery("id", SortDirection.ASC));
        super.postOK(Endpoints.TRANSACTIONS_SEARCH, txQuery);

        // Viewer CANNOT edit budget
        final UpdateBudgetDto editBudget = new UpdateBudgetDto();
        editBudget.setBudgetName("Hacked");
        editBudget.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        editBudget.setActive(true);
        editBudget.setAutoRevise(false);
        editBudget.setBalance(BigDecimal.TEN);
        editBudget.setBudgetCap(BigDecimal.TEN);
        super.put("/budgets/1001", editBudget, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // Viewer CANNOT create expense or income transaction
        final CreateTransactionDto txDto = new CreateTransactionDto();
        txDto.setBudgetId(1001L);
        txDto.setCategoryId(1001L);
        txDto.setType(TransactionType.EXPENSE);
        txDto.setAmount(BigDecimal.TEN);
        txDto.setDateCreated(LocalDateTime.now());
        super.post(Endpoints.TRANSACTIONS, txDto, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // Viewer CANNOT edit or delete transaction
        final EditTransactionDto editTx = new EditTransactionDto();
        editTx.setBudgetId(1001L);
        editTx.setCategoryId(1001L);
        editTx.setType(TransactionType.INCOME);
        editTx.setAmount(BigDecimal.ONE);
        editTx.setDateCreated(LocalDateTime.now());
        super.put("/transactions/1003", editTx, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        super.delete("/transactions/1003", null, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // Viewer CANNOT create/edit category or tag or revision
        final CreateCategoryDto catDto = new CreateCategoryDto();
        catDto.setBudgetId(1001L);
        catDto.setCategoryName("NewCat");
        super.post(Endpoints.CATEGORIES, catDto, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        final UpdateCategoryDto updCat = new UpdateCategoryDto();
        updCat.setCategoryName("UpdatedCat");
        updCat.setActive(true);
        super.put("/categories/1001", updCat, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        final CreateTagDto tagDto = new CreateTagDto();
        tagDto.setBudgetId(1001L);
        tagDto.setTagName("NewTag");
        super.post(Endpoints.TAGS, tagDto, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        final CreateRevisionDto revDto = new CreateRevisionDto();
        revDto.setBudgetId(1001L);
        super.post(Endpoints.REVISIONS, revDto, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testRestrictedExpenseContributor_enforcesTypeCategoryAndOwnTransactionRules()
            throws Exception {
        // Create a second category in budget 1001 that will NOT be allowed for User 2
        final Category disallowedCat = new Category();
        disallowedCat.setCategoryName("RestrictedCat");
        disallowedCat.setBudgetId(1001L);
        disallowedCat.setActive(true);
        disallowedCat.setBudgetCap(BigDecimal.ZERO);
        final Long disallowedCatId = this.categoryRepository.saveAndFlush(disallowedCat).getId();

        // Grant user 2 EXPENSE_CONTRIBUTOR restricted to category 1001 only
        this.budgetPermissionService.saveParticipantPermissions(
                1001L,
                2L,
                BudgetRolePreset.EXPENSE_CONTRIBUTOR.getPermissions(),
                Set.of(1001L)
        );

        // Role preset resolves to CUSTOM because of category restriction
        super.getOK("/budgets/1001",
                jsonPath("$.currentUserAccess.rolePreset", is("CUSTOM")),
                jsonPath("$.currentUserAccess.allowedCategoryIds", containsInAnyOrder(1001)),
                jsonPath("$.currentUserAccess.allowedTransactionTypes", containsInAnyOrder("EXPENSE"))
        );

        // Can create EXPENSE in allowed category 1001
        final CreateTransactionDto expenseDto = new CreateTransactionDto();
        expenseDto.setBudgetId(1001L);
        expenseDto.setCategoryId(1001L);
        expenseDto.setType(TransactionType.EXPENSE);
        expenseDto.setAmount(BigDecimal.valueOf(15));
        expenseDto.setComment("Allowed coffee");
        expenseDto.setDateCreated(LocalDateTime.now());
        super.postOK(Endpoints.TRANSACTIONS, expenseDto,
                jsonPath("$.id", notNullValue()));

        final Transaction createdOwnTx = this.transactionRepository.findAll().stream()
                .filter(t -> "Allowed coffee".equals(t.getComment()))
                .findFirst()
                .orElseThrow();

        // CANNOT create INCOME even in allowed category 1001
        expenseDto.setType(TransactionType.INCOME);
        super.post(Endpoints.TRANSACTIONS, expenseDto, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // CANNOT create EXPENSE in disallowed category of the same budget -> 403
        expenseDto.setType(TransactionType.EXPENSE);
        expenseDto.setCategoryId(disallowedCatId);
        super.post(Endpoints.TRANSACTIONS, expenseDto, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // CANNOT create EXPENSE using category from another budget (1002 belongs to budget 1002) -> 400
        expenseDto.setCategoryId(1002L);
        super.post(Endpoints.TRANSACTIONS, expenseDto, HttpStatus.BAD_REQUEST);

        // CANNOT create COMPENSATE transaction
        expenseDto.setCategoryId(1001L);
        expenseDto.setType(TransactionType.COMPENSATE);
        super.post(Endpoints.TRANSACTIONS, expenseDto, HttpStatus.BAD_REQUEST,
                jsonPath("$.errorCode", is("ERR_0026")));

        // CAN edit own EXPENSE in allowed category 1001
        final EditTransactionDto editOwn = new EditTransactionDto();
        editOwn.setBudgetId(1001L);
        editOwn.setCategoryId(1001L);
        editOwn.setType(TransactionType.EXPENSE);
        editOwn.setAmount(BigDecimal.valueOf(20));
        editOwn.setComment("Edited coffee");
        editOwn.setDateCreated(LocalDateTime.now());
        super.putOK("/transactions/" + createdOwnTx.getId(), editOwn,
                jsonPath("$.comment", is("Edited coffee")));

        // CANNOT flip own EXPENSE to INCOME
        editOwn.setType(TransactionType.INCOME);
        super.put("/transactions/" + createdOwnTx.getId(), editOwn, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // CANNOT move own EXPENSE to disallowed category of the same budget -> 403
        editOwn.setType(TransactionType.EXPENSE);
        editOwn.setCategoryId(disallowedCatId);
        super.put("/transactions/" + createdOwnTx.getId(), editOwn, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // CANNOT edit owner's transaction (1004 is EXPENSE in cat 1001 created by user 1)
        editOwn.setCategoryId(1001L);
        super.put("/transactions/1004", editOwn, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // CANNOT delete owner's transaction
        super.delete("/transactions/1004", null, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // CAN delete own EXPENSE in allowed category 1001
        super.deleteOK("/transactions/" + createdOwnTx.getId(), null);
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testEditAndDeleteAnyTransactionPermission_canModifyOwnerTransaction()
            throws Exception {
        this.budgetPermissionService.saveParticipantPermissions(
                1001L,
                2L,
                Set.of(BudgetPermission.EDIT_ANY_TRANSACTIONS, BudgetPermission.DELETE_ANY_TRANSACTIONS),
                Set.of()
        );

        // User 2 can edit owner's non-system transaction 1004
        final EditTransactionDto editDto = new EditTransactionDto();
        editDto.setBudgetId(1001L);
        editDto.setCategoryId(1001L);
        editDto.setType(TransactionType.EXPENSE);
        editDto.setAmount(BigDecimal.valueOf(50));
        editDto.setComment("Edited by participant");
        editDto.setDateCreated(LocalDateTime.now());
        super.putOK("/transactions/1004", editDto,
                jsonPath("$.comment", is("Edited by participant")));

        // User 2 still cannot edit revised/transfer transaction 1001
        super.put("/transactions/1001", editDto, HttpStatus.BAD_REQUEST,
                jsonPath("$.errorCode", is("ERR_0026")));

        // User 2 can delete owner's non-system transaction 1004
        super.deleteOK("/transactions/1004", null);
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testOwnerCanAssignUpdateAndRemoveParticipantWithRolesAndCategories()
            throws Exception {
        // Assign User 3 with CONTRIBUTOR preset and allowedCategoryIds = [1001]
        final Map<String, Object> assignPayload = new HashMap<>();
        assignPayload.put("budgetId", 1001L);
        assignPayload.put("participantId", 3L);
        assignPayload.put("rolePreset", "CONTRIBUTOR");
        assignPayload.put("allowedCategoryIds", List.of(1001L));

        super.postOK("/budgets/1001/participants", assignPayload,
                jsonPath("$.participants.length()", is(2)),
                jsonPath("$.participants[?(@.id == 3)].rolePreset", hasItem("CUSTOM")),
                jsonPath("$.participants[?(@.id == 3)].allowedCategoryIds[0]", hasItem(1001))
        );

        // Reject category from another budget (1002 belongs to budget 1002)
        final UpdateParticipantPermissionsDto badCatUpdate = new UpdateParticipantPermissionsDto(
                1001L,
                3L,
                BudgetRolePreset.CONTRIBUTOR,
                null,
                Set.of(1002L)
        );
        super.put("/budgets/1001/participants", badCatUpdate, HttpStatus.BAD_REQUEST,
                jsonPath("$.errorCode", is("ERR_0027")));

        // Reject assigning OWNER permission
        final UpdateParticipantPermissionsDto ownerGrant = new UpdateParticipantPermissionsDto(
                1001L,
                3L,
                null,
                Set.of(BudgetPermission.OWNER),
                Set.of()
        );
        super.put("/budgets/1001/participants", ownerGrant, HttpStatus.BAD_REQUEST,
                jsonPath("$.errorCode", is("ERR_0027")));

        // Update User 3 to MANAGER with no category restrictions
        final UpdateParticipantPermissionsDto managerUpdate = new UpdateParticipantPermissionsDto(
                1001L,
                3L,
                BudgetRolePreset.MANAGER,
                null,
                Set.of()
        );
        super.putOK("/budgets/1001/participants", managerUpdate,
                jsonPath("$.participants[?(@.id == 3)].rolePreset", hasItem("MANAGER"))
        );

        // Remove User 3
        final Map<String, Object> unassignPayload = new HashMap<>();
        unassignPayload.put("budgetId", 1001L);
        unassignPayload.put("participantId", 3L);
        super.deleteOK("/budgets/1001/participants", unassignPayload,
                jsonPath("$.participants.length()", is(1)));
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testDelegatedManageParticipants_enforcesAntiEscalation() throws Exception {
        // User 2 gets MANAGE_PARTICIPANTS + CREATE_EXPENSE_TRANSACTION + VIEW_BUDGET restricted to cat 1001
        this.budgetPermissionService.saveParticipantPermissions(
                1001L,
                2L,
                Set.of(
                        BudgetPermission.MANAGE_PARTICIPANTS,
                        BudgetPermission.CREATE_EXPENSE_TRANSACTION
                ),
                Set.of(1001L)
        );

        // Blocked: cannot grant MANAGE_PARTICIPANTS to User 3
        final Map<String, Object> escalateManager = new HashMap<>();
        escalateManager.put("budgetId", 1001L);
        escalateManager.put("participantId", 3L);
        escalateManager.put("permissions", List.of("VIEW_BUDGET", "MANAGE_PARTICIPANTS"));
        escalateManager.put("allowedCategoryIds", List.of(1001L));
        super.post("/budgets/1001/participants", escalateManager, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // Blocked: cannot grant EDIT_BUDGET (actor does not hold it)
        final Map<String, Object> escalateEdit = new HashMap<>();
        escalateEdit.put("budgetId", 1001L);
        escalateEdit.put("participantId", 3L);
        escalateEdit.put("permissions", List.of("VIEW_BUDGET", "EDIT_BUDGET"));
        escalateEdit.put("allowedCategoryIds", List.of(1001L));
        super.post("/budgets/1001/participants", escalateEdit, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // Blocked: cannot grant unrestricted categories when actor is restricted to 1001
        final Map<String, Object> escalateCats = new HashMap<>();
        escalateCats.put("budgetId", 1001L);
        escalateCats.put("participantId", 3L);
        escalateCats.put("permissions", List.of("VIEW_BUDGET", "CREATE_EXPENSE_TRANSACTION"));
        escalateCats.put("allowedCategoryIds", List.of());
        super.post("/budgets/1001/participants", escalateCats, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        // Allowed: assign User 3 with subset (CREATE_EXPENSE_TRANSACTION within cat 1001)
        final Map<String, Object> validAssign = new HashMap<>();
        validAssign.put("budgetId", 1001L);
        validAssign.put("participantId", 3L);
        validAssign.put("permissions", List.of("VIEW_BUDGET", "CREATE_EXPENSE_TRANSACTION"));
        validAssign.put("allowedCategoryIds", List.of(1001L));
        super.postOK("/budgets/1001/participants", validAssign,
                jsonPath("$.participants.length()", is(2)));

        // Allowed: downgrade User 3 to VIEWER within cat 1001 and remove User 3
        final UpdateParticipantPermissionsDto validUpdate = new UpdateParticipantPermissionsDto(
                1001L,
                3L,
                null,
                Set.of(BudgetPermission.VIEW_BUDGET),
                Set.of(1001L)
        );
        super.putOK("/budgets/1001/participants", validUpdate);

        final Map<String, Object> validUnassign = new HashMap<>();
        validUnassign.put("budgetId", 1001L);
        validUnassign.put("participantId", 3L);
        super.deleteOK("/budgets/1001/participants", validUnassign,
                jsonPath("$.participants.length()", is(1)));
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testIndividualDomainPermissions_editBudgetAndPerformRevision() throws Exception {
        this.budgetPermissionService.saveParticipantPermissions(
                1001L,
                2L,
                Set.of(BudgetPermission.EDIT_BUDGET, BudgetPermission.PERFORM_REVISION),
                Set.of()
        );

        final UpdateBudgetDto editBudget = new UpdateBudgetDto();
        editBudget.setBudgetName("Renamed By Participant");
        editBudget.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        editBudget.setActive(true);
        editBudget.setAutoRevise(false);
        editBudget.setBalance(BigDecimal.valueOf(23));
        editBudget.setBudgetCap(BigDecimal.valueOf(50));
        super.putOK("/budgets/1001", editBudget,
                jsonPath("$.budgetName", is("Renamed By Participant")));

        final CreateRevisionDto revDto = new CreateRevisionDto();
        revDto.setBudgetId(1001L);
        revDto.setComment("Participant revision");
        super.postOK(Endpoints.REVISIONS, revDto,
                jsonPath("$.comment", is("Participant revision")));
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    @Sql("classpath:/sql/user-it-data.sql")
    @Sql("classpath:/sql/transfer/budget-it-data.sql")
    @Sql("classpath:/sql/transfer/budgets_participants-it-data.sql")
    @Sql("classpath:/sql/transfer/category-it-data.sql")
    @Sql("classpath:/sql/transfer/transfer-it-data.sql")
    @Sql("classpath:/sql/transfer/transfer_transactions-it-data.sql")
    @Sql("classpath:/sql/transfer/transaction-it-data.sql")
    @Sql(value = "classpath:/sql/transfer/del-transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/transfer/del-transfer_transactions-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/transfer/del-transfer-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/transfer/del-category-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/transfer/del-budgets_participants-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/transfer/del-budget-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    public void testCrossBudgetTransfers_sanitizedOneSidedReadAndStrictTwoBudgetMutations()
            throws Exception {
        // User 2 is participant on budget 1001 (source) only, NOT on 1002 (receiver)
        final TransferSearchQuery searchQuery = new TransferSearchQuery();
        searchQuery.setSourceBudgetId(1001L);
        searchQuery.setPage(new PageQuery(0, 10));
        searchQuery.setSort(new SortQuery("id", SortDirection.ASC));

        // Search returns transfer 234 with receiverBudget sanitized to name-only
        super.postOK(Endpoints.TRANSFERS_SEARCH, searchQuery,
                jsonPath("$.content.length()", is(1)),
                jsonPath("$.content[0].canExecute", is(false)),
                jsonPath("$.content[0].canManage", is(false)),
                jsonPath("$.content[0].receiverBudget.id", is(1002)),
                jsonPath("$.content[0].receiverBudget.budgetName", is("Knigi")),
                jsonPath("$.content[0].receiverBudget.accessible", is(false)),
                jsonPath("$.content[0].receiverBudget.balance").doesNotExist()
        );

        // GET transferTransaction 594 returns sanitized receiver side
        super.getOK("/transfers/transactions/594",
                jsonPath("$.transferTransactionId", is(594)),
                jsonPath("$.canRevert", is(false)),
                jsonPath("$.transfer.sourceBudget.accessible", is(true)),
                jsonPath("$.transfer.receiverBudget.accessible", is(false)),
                jsonPath("$.transfer.receiverBudget.budgetName", is("Knigi")),
                jsonPath("$.transfer.receiverBudget.balance").doesNotExist(),
                jsonPath("$.receiverTransaction.comment").doesNotExist(),
                jsonPath("$.receiverTransaction.categoryId").doesNotExist()
        );

        // Mutations strictly denied (403)
        final CreateTransferDto createTransfer = new CreateTransferDto();
        createTransfer.setSourceBudgetId(1001L);
        createTransfer.setReceiverBudgetId(1002L);
        super.put(Endpoints.TRANSFERS, createTransfer, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        final CreateTransferTransactionDto execDto = new CreateTransferTransactionDto();
        execDto.setTransferId(234L);
        execDto.setAmount(BigDecimal.TEN);
        execDto.setSourceCategoryId(301L);
        execDto.setReceiverCategoryId(302L);
        super.post(Endpoints.TRANSFER_TRANSACTIONS, execDto, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        super.delete("/transfers/transactions/594", null, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    @Sql("classpath:/sql/user-it-data.sql")
    @Sql("classpath:/sql/debt/budget-it-data.sql")
    @Sql("classpath:/sql/debt/budgets_participants-it-data.sql")
    @Sql("classpath:/sql/debt/debt-it-data.sql")
    @Sql(value = "classpath:/sql/debt/del-debt-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/debt/del-budgets_participants-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/debt/del-budget-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    @Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
    public void testCrossBudgetDebts_payDeniedWithoutPermissionOnBothBudgets() throws Exception {
        // User 2 has access to budget 1001 (receiver) only, NOT 1002 (lender)
        final DebtQuery query = new DebtQuery();
        query.setPage(new PageQuery(0, 10));
        query.setSort(new SortQuery("id", SortDirection.ASC));

        super.postOK(Endpoints.DEBTS_SEARCH, query,
                jsonPath("$.content.length()", is(1)),
                jsonPath("$.content[0].canPay", is(false)),
                jsonPath("$.content[0].lenderBudget.accessible", is(false)),
                jsonPath("$.content[0].lenderBudget.balance").doesNotExist()
        );

        final PayDebtDto payDto = new PayDebtDto();
        payDto.setAmount(BigDecimal.TEN);
        super.post("/debts/101/pay", payDto, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));

        final CreateDebtDto createDebt = new CreateDebtDto();
        createDebt.setLenderBudgetId(1002L);
        createDebt.setReceiverBudgetId(1001L);
        createDebt.setDebtAmount(BigDecimal.TEN);
        super.post(Endpoints.DEBTS, createDebt, HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025")));
    }
}
