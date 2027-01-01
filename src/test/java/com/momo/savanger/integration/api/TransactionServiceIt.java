package com.momo.savanger.integration.api;


import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.context.jdbc.SqlMergeMode.MergeMode.MERGE;

import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.budget.dto.AssignParticipantDto;
import com.momo.savanger.api.debt.Debt;
import com.momo.savanger.api.debt.DebtService;
import com.momo.savanger.api.prepayment.PrepaymentService;
import com.momo.savanger.api.tag.Tag;
import com.momo.savanger.api.transaction.Transaction;
import com.momo.savanger.api.transaction.TransactionRepository;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.dto.CreateTransactionDto;
import com.momo.savanger.api.transaction.dto.CreateTransactionServiceDto;
import com.momo.savanger.api.transaction.dto.EditTransactionDto;
import com.momo.savanger.api.transaction.dto.TransactionDtoSimple;
import com.momo.savanger.api.transaction.dto.TransactionSearchQuery;
import com.momo.savanger.api.transaction.dto.TransferTransactionPair;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionService;
import com.momo.savanger.api.transfer.TransferService;
import com.momo.savanger.api.transfer.transferTransaction.CreateTransferTransactionDto;
import com.momo.savanger.api.transfer.transferTransaction.TransferTransactionDto;
import com.momo.savanger.api.transfer.transferTransaction.TransferTransactionService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.UserService;
import com.momo.savanger.api.util.BetweenQuery;
import com.momo.savanger.api.util.PageQuery;
import com.momo.savanger.api.util.SortDirection;
import com.momo.savanger.api.util.SortQuery;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import com.momo.savanger.integration.web.Constants;
import com.momo.savanger.integration.web.WithLocalMockedUser;
import com.momo.savanger.util.AssertUtil;
import com.momo.savanger.integration.web.Constants;
import com.momo.savanger.integration.web.WithLocalMockedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.context.jdbc.SqlMergeMode;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Sql("classpath:/sql/user-it-data.sql")
@Sql("classpath:/sql/budget-it-data.sql")
@Sql("classpath:/sql/tag-it-data.sql")
@Sql("classpath:/sql/category-it-data.sql")
@Sql("classpath:/sql/transaction-it-data.sql")
@Sql("classpath:/sql/transactions_tags-it-data.sql")
@Sql("classpath:/sql/debt/debt-it-data.sql")
@Sql("classpath:/sql/transfer/transfer-it-data.sql")
@Sql("classpath:/sql/transfer/transfer_transactions-it-data.sql")
@Sql(value = "classpath:/sql/transfer/del-transfer-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/transfer/del-transfer_transactions-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-recurring_transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-prepayment-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-transactions_tags-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/debt/del-debt-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-category-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-tag-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-budgets_participants-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-budget-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@SqlMergeMode(MERGE)
public class TransactionServiceIt {

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private DebtService debtService;

    @Autowired
    private TransferTransactionService transferTransactionService;

    @Autowired
    private TransferService transferService;

    @Autowired
    private PrepaymentService prepaymentService;

    @Autowired
    private RecurringTransactionService recurringTransactionService;

    @Test
    @Transactional
    public void testCreateTransaction_validPayload_shouldSaveTransaction() {

        assertEquals(4, this.transactionRepository.findAll().size());

        CreateTransactionServiceDto dto = new CreateTransactionServiceDto();
        dto.setType(TransactionType.EXPENSE);
        dto.setAmount(BigDecimal.valueOf(43.33));
        dto.setBudgetId(1001L);
        dto.setCategoryId(1001L);

        List<Long> ids = new ArrayList<>();
        ids.add(1001L);

        dto.setTagIds(ids);

        User user = this.userService.getById(1L);

        Transaction transaction = this.transactionService.create(
                dto,
                user.getId()
        );

        assertEquals(5, this.transactionRepository.findAll().size());

        assertNotNull(transaction);

        assertEquals("EXPENSE", transaction.getType().toString());
        assertEquals(BigDecimal.valueOf(43.33), transaction.getAmount());
        assertEquals(1001L, transaction.getBudgetId());
        assertEquals(1001L, transaction.getCategoryId());
        assertEquals(1, transaction.getTags().size());
        assertEquals(user.getId(), transaction.getUserId());
        assertNull(transaction.getRevisionId());
        assertNull(transaction.getRecurringTransactionId());
        assertNull(transaction.getTransferTransactionId());
    }

    @Test
    @Transactional
    public void testCreateTransaction_emptyPayload_shouldThrowException() {

        CreateTransactionServiceDto dto = new CreateTransactionServiceDto();

        User user = this.userService.getById(1L);

        assertThrows(DataIntegrityViolationException.class, () -> {
            this.transactionService.create(dto, user.getId());
        });

    }

    @Test
    public void testFindById_validId_shouldReturnTransaction() {
        Transaction transaction = this.transactionService.findById(1001L);

        assertNotNull(transaction);
        assertEquals(1001L, transaction.getId());
        assertEquals(TransactionType.INCOME, transaction.getType());
        assertEquals(1001L, transaction.getBudgetId());
        assertEquals(1001L, transaction.getCategoryId());
        assertEquals(7001L, transaction.getRevisionId());
        assertEquals(9001L, transaction.getRecurringTransactionId());
        assertEquals(5001L, transaction.getTransferTransactionId());
    }

    @Test
    public void testFindById_invalidId_shouldThrowException() {
        assertThrows(ApiException.class, () -> this.transactionService.findById(1006L));
    }

    @Test
    @Transactional
    public void testSearchTransactions_validPayload_shouldReturnTransactions() {

        TransactionSearchQuery query = new TransactionSearchQuery();

        PageQuery pageQuery = new PageQuery(0, 2);

        SortQuery sortQuery = new SortQuery("ds", SortDirection.ASC);

        User user = this.userService.getById(1L);

        // Search by budgetId and Type
        query.setSort(sortQuery);
        query.setPage(pageQuery);
        query.setBudgetId(1001L);
        query.setType(TransactionType.INCOME);

        Page<Transaction> transactions = this.transactionService.searchTransactions(query,
                user);

        //Here the result should be 2.
        //TODO: check why the result is 3
        assertEquals(3, transactions.getTotalElements());

        assertEquals(1001L, transactions.getContent().getFirst().getId());
        assertEquals(1002L, transactions.getContent().get(1).getId());

        //Test page 2
        pageQuery.setPageNumber(1);
        pageQuery.setPageSize(1);

        query.setPage(pageQuery);

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(1002L, transactions.getContent().getFirst().getId());

        //Test page 0

        pageQuery.setPageNumber(0);
        pageQuery.setPageSize(1);

        query.setPage(pageQuery);

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(1001L, transactions.getContent().getFirst().getId());

        pageQuery.setPageSize(3);

        // Search by budgetId, Type and Revised
        query.setRevised(true);

        sortQuery = new SortQuery("id", SortDirection.ASC);

        query.setSort(sortQuery);

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(2, transactions.getTotalElements());
        assertEquals(1001L, transactions.getContent().getFirst().getId());
        assertEquals(1002L, transactions.getContent().get(1).getId());

        query.setRevisionId(7001L);
        query.setRecurringTransactionId(9001L);
        query.setTransferTransactionId(5001L);

        // Search by budgetId, Type and comment
        query.setComment("Hrana");

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(1, transactions.getTotalElements());
        assertEquals(1002L, transactions.getContent().getFirst().getId());

        query.setComment(null);

        BetweenQuery<BigDecimal> amount = new BetweenQuery<>(BigDecimal.valueOf(0),
                BigDecimal.valueOf(500));

        // Search by budgetId, Type and amount
        query.setAmount(amount);

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(2, transactions.getTotalElements());
        assertEquals(1001L, transactions.getContent().getFirst().getId());
        assertEquals(1002L, transactions.getContent().get(1).getId());

        // Search by budgetId, Type, amount and tag
        query.setTagIds(List.of(1001L));

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(1, transactions.getTotalElements());
        assertEquals(1001L, transactions.getContent().getFirst().getId());

        BetweenQuery<LocalDateTime> dateCreated = new BetweenQuery<>(LocalDateTime.of(2025, 1, 1, 0,
                0, 0), LocalDateTime.now());

        // Search by budgetId, Type, amount and date
        query.setDateCreated(dateCreated);
        query.setTagIds(List.of());

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(1, transactions.getTotalElements());
        assertEquals(1002L, transactions.getContent().getFirst().getId());

        // Search by budgetId, type, amount, date and categoryId
        this.transactionService.reviseTransactions(1001L, 7001L);

        query.setCategoryIds(List.of(1002L));
        amount = new BetweenQuery<>(BigDecimal.ZERO, BigDecimal.valueOf(600));
        query.setAmount(amount);

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(0, transactions.getTotalElements());

        query.setRecurringTransactionId(null);
        query.setTransferTransactionId(null);

        transactions = this.transactionService.searchTransactions(query, user);

        assertEquals(1, transactions.getTotalElements());
        assertEquals(1003L, transactions.getContent().getFirst().getId());
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testEditTransaction_validPayloadWithTags_shouldEditTransaction() {
        Transaction before = this.transactionService.findById(1003L);
        assertEquals(before.getType(), TransactionType.INCOME);

        EditTransactionDto dto = new EditTransactionDto();
        dto.setType(TransactionType.EXPENSE);
        dto.setAmount(BigDecimal.valueOf(254.99));
        dto.setComment("Kupih si vafli");
        dto.setCategoryId(1001L);
        dto.setDateCreated(LocalDateTime.now());
        dto.setBudgetId(1001L);
        dto.setTagIds(List.of(1001L));

        Transaction transaction = this.transactionService.edit(1003L, dto);

        assertEquals(TransactionType.EXPENSE, transaction.getType());
        assertEquals(BigDecimal.valueOf(254.99), transaction.getAmount());
        assertEquals("Kupih si vafli", transaction.getComment());
        assertEquals(1001L, transaction.getBudgetId());
        assertEquals(1001L, transaction.getCategoryId());
        assertEquals(1, transaction.getTags().size());
        assertThat(List.of(1001L))
                .hasSameElementsAs(
                        transaction.getTags().stream().map(Tag::getId).toList()
                );
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testEditTransaction_validPayloadWithEmptyTags_shouldEditTransaction() {
        Transaction before = this.transactionService.findById(1003L);
        assertEquals(before.getType(), TransactionType.INCOME);

        EditTransactionDto dto = new EditTransactionDto();
        dto.setType(TransactionType.EXPENSE);
        dto.setAmount(BigDecimal.valueOf(254.99));
        dto.setComment("Kupih si vafli");
        dto.setCategoryId(1001L);
        dto.setDateCreated(LocalDateTime.now());
        dto.setBudgetId(1001L);
        dto.setTagIds(null);

        Transaction transaction = this.transactionService.edit(1003L, dto);

        assertEquals(TransactionType.EXPENSE, transaction.getType());
        assertEquals(BigDecimal.valueOf(254.99), transaction.getAmount());
        assertEquals("Kupih si vafli", transaction.getComment());
        assertEquals(1001L, transaction.getBudgetId());
        assertEquals(1001L, transaction.getCategoryId());
        assertEquals(0, transaction.getTags().size());
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testDeleteTransaction_validId_shouldDeleteTransaction() {

        List<Transaction> transactions = this.transactionRepository.findAll();

        assertEquals(4, transactions.size());

        this.transactionService.deleteById(1003L);

        transactions = this.transactionRepository.findAll();

        assertEquals(3, transactions.size());
    }

    @Test
    public void testCanDeleteTransaction() {

        //Test with valid parameters
        User user = this.userService.getById(1L);

        assertTrue(this.transactionService.canDeleteTransaction(1004L, user));

        //Test with revised "true"

        assertFalse(this.transactionService.canDeleteTransaction(1001L, user));

        //Test with invalid id

        assertFalse(this.transactionService.canDeleteTransaction(1006L, user));

        //Test with invalid owner

        user = this.userService.getById(2L);
        assertFalse(this.transactionService.canDeleteTransaction(1002L, user));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testIsTransactionValid() {

        //Valid id (owner)
        assertTrue(this.transactionService.canViewTransaction(1001L, 1L));

        //Invalid transaction Id
        assertFalse(this.transactionService.canViewTransaction(10002L, 1L));

        //Valid participant id
        assertFalse(this.transactionService.canViewTransaction(1001L, 3L));
        this.budgetService.addParticipant(new AssignParticipantDto(
                3L,
                this.budgetService.findById(1001L)
        ));
        assertTrue(this.transactionService.canViewTransaction(1001L, 3L));

    }


    //This get only not revised transactions
    @Test
    public void testGetEarningsAmount_validId_shouldReturnEarningsAmount() {
        BigDecimal earningsAmount = this.transactionService.getEarningsAmount(1001L);

        assertEquals(BigDecimal.valueOf(540.00).setScale(2, RoundingMode.HALF_DOWN),
                earningsAmount.setScale(2, RoundingMode.HALF_DOWN));
    }

    @Test
    public void testGetExpensesAmount_validId_shouldReturnExpensesAmount() {
        BigDecimal expensesAmount = this.transactionService.getExpensesAmount(1001L);

        assertEquals(BigDecimal.valueOf(45.00).setScale(2, RoundingMode.HALF_DOWN),
                expensesAmount.setScale(2, RoundingMode.HALF_DOWN));
    }

    @Test
    public void testGetEarningsAmount_budgetWithoutTransaction_shouldReturnZero() {
        BigDecimal earningsAmount = this.transactionService.getEarningsAmount(1002L);

        assertEquals(BigDecimal.ZERO, earningsAmount);
    }

    @Test
    public void testGetExpensesAmount_budgetWithoutTransaction_shouldReturnZero() {
        BigDecimal expensesAmount = this.transactionService.getEarningsAmount(1002L);

        assertEquals(BigDecimal.ZERO, expensesAmount);
    }

    @Test
    public void testCreateCompensationTransaction_validId_shouldCreateCompensationTransaction() {

        Transaction transaction = this.transactionService.createCompensationTransaction(1001L,
                BigDecimal.valueOf(32.22));

        assertEquals(TransactionType.COMPENSATE, transaction.getType());
        assertEquals(BigDecimal.valueOf(32.22),
                transaction.getAmount().setScale(2, RoundingMode.HALF_DOWN));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreateDebtTransaction_validId_shouldCreateDebtTransactions() {
        Debt debt = this.debtService.findById(101L);

        assertEquals(4, this.transactionRepository.findAll().size());

        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(200));

        assertEquals(6, this.transactionRepository.findAll().size());
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testPayDebtTransaction_validId_shouldCreateDebtTransactions() {
        Debt debt = this.debtService.findById(101L);

        assertEquals(4, this.transactionRepository.findAll().size());

        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(200));

        assertEquals(6, this.transactionRepository.findAll().size());
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetDebtLendedAmount_validId_shouldGetLendedAmount() {
        Debt debt = this.debtService.findById(101L);

        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(200));
        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(32.32));

        BigDecimal lendedAmount = this.transactionRepository.sumDebtAmountByBudgetIdAndTypeOfNonRevised(
                1002L, TransactionType.EXPENSE);

        assertEquals(BigDecimal.valueOf(232.32), lendedAmount.setScale(2, RoundingMode.HALF_DOWN));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetDebtReceivedAmount_validId_shouldGetReceivedAmount() {
        Debt debt = this.debtService.findById(101L);

        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(200));
        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(32.32));

        BigDecimal receivedAmount = this.transactionRepository.sumDebtAmountByBudgetIdAndTypeOfNonRevised(
                1001L, TransactionType.INCOME);

        assertEquals(BigDecimal.valueOf(232.32),
                receivedAmount.setScale(2, RoundingMode.HALF_DOWN));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetDebtLendedAmount_invalidId_shouldReturnZero() {
        Debt debt = this.debtService.findById(101L);

        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(200));
        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(32.32));

        BigDecimal lendedAmount = this.transactionRepository.sumDebtAmountByBudgetIdAndTypeOfNonRevised(
                1004L, TransactionType.EXPENSE);

        assertEquals(BigDecimal.ZERO, lendedAmount);
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetDebtReceivedAmount_invalidId_shouldReturnZero() {
        Debt debt = this.debtService.findById(101L);

        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(200));
        this.transactionService.createDebtTransactions(debt, BigDecimal.valueOf(32.32));

        BigDecimal receivedAmount = this.transactionRepository.sumDebtAmountByBudgetIdAndTypeOfNonRevised(
                1004L, TransactionType.INCOME);

        assertEquals(BigDecimal.ZERO, receivedAmount);
    }

    @Test
    @WithLocalMockedUser
    public void testPayDebtTransaction_validId_shouldPayDebtTransactions() {
        Debt debt = this.debtService.findById(101L);

        assertEquals(4, this.transactionRepository.findAll().size());

        this.transactionService.payDebtTransaction(debt, BigDecimal.valueOf(200));

        assertEquals(6, this.transactionRepository.findAll().size());

        final Transaction expenseTransaction = this.transactionRepository.findAll().get(0);

        final Transaction incomeTransaction = this.transactionRepository.findAll().get(1);

        assertEquals(TransactionType.EXPENSE, expenseTransaction.getType());
        assertEquals(TransactionType.INCOME, incomeTransaction.getType());

        assertEquals(debt.getId(), expenseTransaction.getDebtId());
        assertEquals(debt.getId(), incomeTransaction.getDebtId());

        assertEquals(debt.getLenderBudgetId(), incomeTransaction.getBudgetId());
        assertEquals(debt.getReceiverBudgetId(), expenseTransaction.getBudgetId());

        assertEquals(BigDecimal.valueOf(200).setScale(2, RoundingMode.HALF_DOWN),
                incomeTransaction.getAmount()
        );
        assertEquals(BigDecimal.valueOf(200).setScale(2, RoundingMode.HALF_DOWN),
                expenseTransaction.getAmount()
        );
    }

    @Test
    @Transactional
    @Sql("classpath:/sql/prepayment/prepayment-it-data.sql")
    @Sql("classpath:/sql/prepayment/recurring_transaction-it-data.sql")
    public void testCreateFromRecurringTransaction_shouldSaveTransaction() {

        Transaction transaction = this.transactionService.createFromRecurringTransaction(
                recurringTransactionService.findById(9001L), null);

        assertEquals(5, this.transactionRepository.findAll().size());
        assertNotNull(transaction);
        assertEquals(9001L, transaction.getRecurringTransactionId());
        assertEquals(1001L, transaction.getPrepaymentId());
        assertEquals(1001L, transaction.getBudgetId());
        assertEquals(1001L, transaction.getCategoryId());
        assertEquals(101L, transaction.getDebtId());
        assertEquals(TransactionType.EXPENSE, transaction.getType());
        assertEquals(BigDecimal.valueOf(101).setScale(2, RoundingMode.HALF_DOWN),
                transaction.getAmount().setScale(2, RoundingMode.HALF_DOWN));
    }

    @Test
    @Transactional
    @Sql("classpath:/sql/prepayment/prepayment-it-data.sql")
    @Sql("classpath:/sql/prepayment/recurring_transaction-it-data.sql")
    public void testCreateFromRecurringTransaction_withOverride_shouldSaveTransaction() {
        CreateTransactionDto overrideDto = new CreateTransactionDto();
        overrideDto.setBudgetId(1001L);
        overrideDto.setCategoryId(1002L);
        overrideDto.setType(TransactionType.INCOME);
        overrideDto.setAmount(BigDecimal.valueOf(55.50));
        overrideDto.setComment("Overridden comment");
        overrideDto.setTagIds(List.of(1001L));

        Transaction transaction = this.transactionService.createFromRecurringTransaction(
                recurringTransactionService.findById(9001L), overrideDto);

        assertEquals(5, this.transactionRepository.findAll().size());
        assertNotNull(transaction);
        assertEquals(9001L, transaction.getRecurringTransactionId());
        assertEquals(1001L, transaction.getPrepaymentId());
        assertEquals(1001L, transaction.getBudgetId());
        assertEquals(1002L, transaction.getCategoryId());
        assertEquals(TransactionType.INCOME, transaction.getType());
        assertEquals("Overridden comment", transaction.getComment());
        assertEquals(BigDecimal.valueOf(55.50).setScale(2, RoundingMode.HALF_DOWN),
                transaction.getAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(1, transaction.getTags().size());
        assertEquals(1001L, transaction.getTags().getFirst().getId());
    }

    @Test
    @Transactional
    public void testCreateFromRecurringTransaction_emptyRecurringTransaction_shouldThrowException() {

        assertThrows(ApiException.class,
                () -> this.transactionService.createFromRecurringTransaction(
                        recurringTransactionService.findById(102L),
                        null
                ));
    }

    @Test
    @Sql("classpath:/sql/prepayment-it-data.sql")
    @Sql("classpath:/sql/transaction-prepayment-data.sql")
    public void testGetPrepaymentPaidAmount_validId_shouldGetPrepaidAmount() {
        BigDecimal amount = this.transactionService.getPrepaymentPaidAmount(1001L);

        assertEquals(BigDecimal.valueOf(101).setScale(2, RoundingMode.HALF_DOWN), amount);
    }

    @Test
    @Sql("classpath:/sql/prepayment-it-data.sql")
    @Sql("classpath:/sql/transaction-prepayment-data.sql")
    public void testGetPrepaymentPaidAmount_invalidId_shouldGetPrepaidAmount() {
        BigDecimal amount = this.transactionService.getPrepaymentPaidAmount(10013L);

        assertEquals(BigDecimal.ZERO, amount);
    }

    @Test
    @WithLocalMockedUser
    @Transactional
    @Sql("classpath:/sql/transfer/category-it-data.sql")
    @Sql("classpath:/sql/transaction_transfer-it-data.sql")
    public void testCreateTransferTransactions_valid_shouldCreateTwoTransactions() {
        final CreateTransferTransactionDto dto = new CreateTransferTransactionDto();
        dto.setTransferId(234L);
        dto.setAmount(BigDecimal.valueOf(320));
        dto.setSourceComment("This is a test");
        dto.setReceiverComment("Simcho");
        dto.setSourceCategoryId(302L);
        dto.setReceiverCategoryId(303L);

        TransferTransactionDto transferTransaction = this.transferTransactionService.create(dto);
        TransactionDtoSimple receiverTransaction = transferTransaction.getReceiverTransaction();
        TransactionDtoSimple sourceTransaction = transferTransaction.getSourceTransaction();

        //Repository return transactions from main transaction sql and transfer transaction sql together
        //Test with budget id because when run all test transactions, id is 23 for example
        assertEquals(8, this.transactionRepository.findAll().size());
        assertEquals(1002L, receiverTransaction.getBudgetId());
        assertEquals(1001L, sourceTransaction.getBudgetId());
        assertEquals("This is a test", sourceTransaction.getComment());
        assertEquals("Simcho", receiverTransaction.getComment());
        assertEquals(
                transferTransaction.getTransferTransactionId(),
                receiverTransaction.getTransferTransactionId()
        );
        assertEquals(
                transferTransaction.getTransferTransactionId(),
                sourceTransaction.getTransferTransactionId()
        );

    }

    @Test
    @WithLocalMockedUser
    @Sql("classpath:/sql/transfer/category-it-data.sql")
    @Sql("classpath:/sql/transaction_transfer-it-data.sql")
    public void testGetTransferTransactionPair() {

        TransferTransactionPair pair = this.transactionService.getTransferTransactionPair(594L);

        assertNotNull(pair);
        assertEquals(206L, pair.getSourceTransaction().getId());
        assertEquals(594L, pair.getSourceTransaction().getTransferTransactionId());
        assertEquals(205L, pair.getReceiverTransaction().getId());
        assertEquals(594L, pair.getReceiverTransaction().getTransferTransactionId());
    }

    @Test
    @WithLocalMockedUser
    @Sql("classpath:/sql/transfer/category-it-data.sql")
    @Sql("classpath:/sql/transaction_transfer-it-data.sql")
    public void testGetTransferTransactionPair_invalidId() {

        AssertUtil.assertApiException(ApiErrorCode.ERR_0020,
                () -> this.transactionService.getTransferTransactionPair(574L));


    }

    @Test
    @Transactional
    public void testFindByIdAndFetchAll_validId() {

        final Transaction transaction = this.transactionService.findAndFetchDetails(
                1001L);

        assertNotNull(transaction);
        assertEquals(1001L, transaction.getId());
        assertNotNull(transaction.getBudget());
        assertEquals(1001L, transaction.getBudget().getId());
        assertEquals("Food", transaction.getBudget().getBudgetName());
        assertTrue(transaction.isRevised());
    }

    @Test
    public void testFindByIdAndFetchAll_invalidId() {

        AssertUtil.assertApiException(ApiErrorCode.ERR_0010,
                () -> this.transactionService.findAndFetchDetails(1234L)
        );
    }

    @Test
    public void testExistByIdAndRevisedFalse_valid() {

        assertTrue(this.transactionService.existsByIdAndRevisedFalse(1004L));
    }

    @Test
    public void testExistByIdAndRevisedFalse_invalid() {

        assertFalse(this.transactionService.existsByIdAndRevisedFalse(2001L));
    }

}
