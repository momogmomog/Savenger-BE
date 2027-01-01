package com.momo.savanger.integration.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.budget.dto.BudgetStatistics;
import com.momo.savanger.api.debt.Debt;
import com.momo.savanger.api.debt.DebtService;
import com.momo.savanger.api.prepayment.CreatePrepaymentDto;
import com.momo.savanger.api.prepayment.PrepaymentService;
import com.momo.savanger.api.transaction.Transaction;
import com.momo.savanger.api.transaction.TransactionRepository;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.dto.CreateTransactionDto;
import com.momo.savanger.api.transaction.dto.CreateTransactionServiceDto;
import com.momo.savanger.api.transaction.recurring.CreateRecurringTransactionDto;
import com.momo.savanger.api.transaction.recurring.RecurringTransaction;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionExecutionService;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionRepository;
import com.momo.savanger.api.transaction.recurring.RecurringTransactionService;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import com.momo.savanger.integration.web.Constants;
import com.momo.savanger.integration.web.WithLocalMockedUser;
import com.momo.savanger.util.AssertUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Sql("classpath:/sql/user-it-data.sql")
@Sql("classpath:/sql/prepayment/budget-it-data.sql")
@Sql("classpath:/sql/prepayment/budgets_participants-it-data.sql")
@Sql("classpath:/sql/prepayment/tag-it-data.sql")
@Sql("classpath:/sql/prepayment/category-it-data.sql")
@Sql("classpath:/sql/prepayment/transaction-it-data.sql")
@Sql("classpath:/sql/prepayment/transactions_tags-it-data.sql")
@Sql("classpath:/sql/prepayment/revision-it-data.sql")
@Sql("classpath:/sql/prepayment/debt-it-data.sql")
@Sql("classpath:/sql/prepayment/prepayment-it-data.sql")
@Sql("classpath:/sql/prepayment/recurring_transaction-it-data.sql")
@Sql(value = "classpath:/sql/prepayment/del-recurring_transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-prepayment-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-revision-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-transactions_tags-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-debt-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-category-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-tag-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-budgets_participants-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-budget-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
public class RecurringTransactionServiceIt {

    @Autowired
    private RecurringTransactionService rTransactionService;

    @Autowired
    private RecurringTransactionRepository rTransactionRepository;

    @Autowired
    private PrepaymentService prepaymentService;

    @Autowired
    private RecurringTransactionExecutionService recurringTransactionExecutionService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private DebtService debtService;

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private TransactionService transactionService;

    @Test
    @Transactional
    public void testCreate_prepaymentPayload_shouldCreateRTransaction() {
        assertEquals(1, this.rTransactionRepository.findAll().size());

        CreateRecurringTransactionDto transactionDto = new CreateRecurringTransactionDto();
        transactionDto.setBudgetId(1001L);
        transactionDto.setType(TransactionType.EXPENSE);
        transactionDto.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        transactionDto.setCategoryId(1001L);
        transactionDto.setAutoExecute(false);
        transactionDto.setAmount(BigDecimal.valueOf(0.80));

        CreatePrepaymentDto createPrepaymentDto = new CreatePrepaymentDto();
        createPrepaymentDto.setName("test");
        createPrepaymentDto.setAmount(BigDecimal.valueOf(10));
        createPrepaymentDto.setBudgetId(1001L);
        createPrepaymentDto.setPaidUntil(LocalDateTime.now().plusMonths(12));
        createPrepaymentDto.setRecurringTransaction(transactionDto);

        this.prepaymentService.create(createPrepaymentDto);

        assertEquals(2, this.rTransactionRepository.findAll().size());
    }

    @Test
    @Transactional
    public void testCreate_validPayload_shouldCreateRTransaction() {
        assertEquals(1, this.rTransactionRepository.findAll().size());

        CreateRecurringTransactionDto transactionDto = new CreateRecurringTransactionDto();
        transactionDto.setBudgetId(1001L);
        transactionDto.setType(TransactionType.EXPENSE);
        transactionDto.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        transactionDto.setCategoryId(1001L);
        transactionDto.setAutoExecute(false);
        transactionDto.setAmount(BigDecimal.valueOf(0.80));

        RecurringTransaction rTransaction = this.rTransactionService.create(transactionDto);

        assertEquals(2, this.rTransactionRepository.findAll().size());

        //Test data
        assertEquals(transactionDto.getBudgetId(),
                rTransaction.getBudgetId());
        assertEquals(transactionDto.getType(),
                rTransaction.getType());
        assertEquals(transactionDto.getRecurringRule(),
                rTransaction.getRecurringRule());
        assertEquals(transactionDto.getCategoryId(),
                rTransaction.getCategoryId());
        assertEquals(transactionDto.getAutoExecute(),
                rTransaction.getAutoExecute());
        assertEquals(transactionDto.getAmount(),
                rTransaction.getAmount());
    }

    @Test
    @Transactional
    public void testCreate_emptyPayload_shouldThrowException() {

        CreateRecurringTransactionDto transactionDto = new CreateRecurringTransactionDto();

        assertThrows(IllegalArgumentException.class,
                () -> this.rTransactionService.create(transactionDto)
        );
    }

    @Test
    public void testFindById_validId_shouldReturnRTransaction() {

        assertNotNull(this.rTransactionService.findById(9001L));
    }

    @Test
    public void testFindById_invalidId_shouldThrowException() {
        AssertUtil.assertApiException(ApiErrorCode.ERR_0016,
                () -> this.rTransactionService.findById(2399L));
    }

    @Test
    public void testRecurringTransactionExist_valid_shouldReturnTrue() {
        assertTrue(this.rTransactionService.recurringTransactionExists(9001L, 1001L));
    }

    @Test
    public void testRecurringTransactionExist_invalidRTransactionId_shouldReturnFalse() {
        assertFalse(this.rTransactionService.recurringTransactionExists(10001L, 1001L));
    }

    @Test
    public void testRecurringTransactionExist_invalidBudgetId_shouldReturnFalse() {
        assertFalse(this.rTransactionService.recurringTransactionExists(9001L, 1002L));
    }


    @Test
    public void testFindByIdIfExist_validId_shouldReturnRTransaction() {
        assertNotNull(this.rTransactionService.findByIdIfExists(9001L));
    }

    @Test
    public void testFindByIdIfExist_invalidId_shouldReturnOptionalEmpty() {
        assertEquals(Optional.empty(), this.rTransactionService.findByIdIfExists(10001L));
    }

    @Test
    public void testUpdateRecurringTransaction_shouldUpdateRTransaction() {
        RecurringTransaction recurringTransaction = this.rTransactionService.findById(9001L);

        assertEquals(BigDecimal.valueOf(101).setScale(2, RoundingMode.HALF_DOWN),
                recurringTransaction.getAmount());

        recurringTransaction.setAmount(BigDecimal.valueOf(20));

        this.rTransactionService.updateRecurringTransaction(recurringTransaction);

        recurringTransaction = this.rTransactionService.findById(9001L);

        assertEquals(BigDecimal.valueOf(20).setScale(2, RoundingMode.HALF_DOWN),
                recurringTransaction.getAmount());
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testPay_validPayload_shouldCreateTransaction() {

        RecurringTransaction recurringTransaction = this.recurringTransactionExecutionService.payPrepayment(
                9001L
        );

        //Test remaining amount
        assertEquals(
                BigDecimal.valueOf(99).setScale(2, RoundingMode.HALF_DOWN),
                recurringTransaction.getPrepayment().getRemainingAmount()
        );

        //Test update date in prepayment
        assertEquals(LocalDateTime.now().toLocalDate(),
                recurringTransaction.getUpdateDate().toLocalDate());

        //Test next date in rTransactions
        assertEquals(LocalDateTime.of(2025, 8, 4, 14, 14, 52),
                recurringTransaction.getNextDate());

        //Test transaction size
        assertEquals(2, this.transactionRepository.findAll().size());

        Transaction createdTransaction = this.transactionRepository.findAll().stream()
                .filter(t -> t.getRecurringTransactionId() != null)
                .findFirst()
                .orElse(null);
        assertNotNull(createdTransaction);
        assertEquals(9001L, createdTransaction.getRecurringTransactionId());
        assertEquals(1001L, createdTransaction.getPrepaymentId());

        //Test if remaining amount is smaller than transaction amount

        recurringTransaction = this.recurringTransactionExecutionService.payPrepayment(9001L);

        assertEquals(BigDecimal.valueOf(0).setScale(2, RoundingMode.HALF_DOWN),
                recurringTransaction.getPrepayment().getRemainingAmount());

        //Test is prepayment completed
        assertEquals(true, recurringTransaction.getCompleted());

        //Test if prepayment is completed already

        assertThrows(
                ApiException.class,
                () -> this.recurringTransactionExecutionService.payPrepayment(9001L)
        );
    }

    @Test
    public void testPay_invalidId_shouldThrowException() {

        assertThrows(
                ApiException.class,
                () -> this.recurringTransactionExecutionService.payPrepayment(10001L)
        );

    }

    @Test
    public void testFindByIdAndFetchAll_validId() {

        final RecurringTransaction recurringTransaction = this.rTransactionService.findByIdFetchAll(
                9001L);

        assertNotNull(recurringTransaction);
        assertEquals(9001L, recurringTransaction.getId());
        assertNotNull(recurringTransaction.getPrepayment());
        assertEquals(1001L, recurringTransaction.getPrepayment().getId());
        assertEquals("netsurf", recurringTransaction.getPrepayment().getName());
    }

    @Test
    public void testFindByIdAndFetchAll_invalidId() {

        AssertUtil.assertApiException(ApiErrorCode.ERR_0016,
                () -> this.rTransactionService.findByIdFetchAll(1234L)
        );
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testExecute_validPayload_shouldCreateTransactionWithRecurringTransactionId() {
        CreateRecurringTransactionDto createDto = new CreateRecurringTransactionDto();
        createDto.setBudgetId(1001L);
        createDto.setType(TransactionType.EXPENSE);
        createDto.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        createDto.setCategoryId(1001L);
        createDto.setAutoExecute(false);
        createDto.setAmount(BigDecimal.valueOf(100));

        RecurringTransaction rTransactionWithoutPrepayment = this.rTransactionService.create(
                createDto
        );

        CreateTransactionDto overrideDto = new CreateTransactionDto();
        overrideDto.setBudgetId(1001L);
        overrideDto.setCategoryId(1001L);
        overrideDto.setType(TransactionType.EXPENSE);
        overrideDto.setAmount(BigDecimal.valueOf(50));
        overrideDto.setComment("Executed recurring");

        RecurringTransaction executed = this.recurringTransactionExecutionService.execute(
                rTransactionWithoutPrepayment.getId(),
                overrideDto
        );

        assertNotNull(executed);
        assertNull(executed.getPrepaymentId());
        assertEquals(1, executed.getOccurrences());
        assertEquals(2, this.transactionRepository.findAll().size());

        Transaction createdTransaction = this.transactionRepository.findAll().stream()
                .filter(t -> t.getRecurringTransactionId() != null)
                .findFirst()
                .orElse(null);

        assertNotNull(createdTransaction);
        assertEquals(
                rTransactionWithoutPrepayment.getId(),
                createdTransaction.getRecurringTransactionId()
        );
        assertNull(createdTransaction.getPrepaymentId());
        assertEquals(BigDecimal.valueOf(50), createdTransaction.getAmount());
        assertEquals("Executed recurring", createdTransaction.getComment());
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testExecute_withPrepaymentAttached_shouldApplyOverrideAndUpdatePrepayment() {
        CreateTransactionDto overrideDto = new CreateTransactionDto();
        overrideDto.setBudgetId(1001L);
        overrideDto.setCategoryId(1001L);
        overrideDto.setType(TransactionType.EXPENSE);
        overrideDto.setAmount(BigDecimal.valueOf(50));
        overrideDto.setComment("Executed recurring prepayment");

        RecurringTransaction executed = this.recurringTransactionExecutionService.execute(
                9001L,
                overrideDto
        );

        assertNotNull(executed);
        assertEquals(1001L, executed.getPrepaymentId());
        assertEquals(1, executed.getOccurrences());
        assertEquals(
                BigDecimal.valueOf(150).setScale(2, RoundingMode.HALF_DOWN),
                executed.getPrepayment().getRemainingAmount().setScale(2, RoundingMode.HALF_DOWN)
        );
        assertFalse(executed.getPrepayment().getCompleted());
        assertEquals(2, this.transactionRepository.findAll().size());

        Transaction createdTransaction = this.transactionRepository.findAll().stream()
                .filter(t -> t.getRecurringTransactionId() != null)
                .findFirst()
                .orElse(null);

        assertNotNull(createdTransaction);
        assertEquals(9001L, createdTransaction.getRecurringTransactionId());
        assertEquals(1001L, createdTransaction.getPrepaymentId());
        assertEquals(BigDecimal.valueOf(50), createdTransaction.getAmount());
        assertEquals("Executed recurring prepayment", createdTransaction.getComment());

        // Execute again with override amount (180) exceeding remaining prepayment amount (150)
        overrideDto.setAmount(BigDecimal.valueOf(180));
        executed = this.recurringTransactionExecutionService.execute(9001L, overrideDto);

        assertEquals(
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_DOWN),
                executed.getPrepayment().getRemainingAmount().setScale(2, RoundingMode.HALF_DOWN)
        );
        assertTrue(executed.getPrepayment().getCompleted());
        assertTrue(executed.getCompleted());
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testExecute_withDebtAttached_shouldPayDebtAndCreateTransactions() {
        CreateRecurringTransactionDto createDto = new CreateRecurringTransactionDto();
        createDto.setBudgetId(1001L);
        createDto.setDebtId(101L);
        createDto.setType(TransactionType.EXPENSE);
        createDto.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        createDto.setCategoryId(1001L);
        createDto.setAutoExecute(false);
        createDto.setIncludeInBalance(false);
        createDto.setAmount(BigDecimal.valueOf(100));
        createDto.setComment("Recurring debt payment");
        createDto.setTagIds(List.of(1001L));

        RecurringTransaction debtRTransaction = this.rTransactionService.create(createDto);

        Debt debt = this.debtService.findById(101L);
        BudgetStatistics lenderBudgetStats = this.budgetService.getStatistics(
                debt.getLenderBudgetId());
        BudgetStatistics receiverBudgetStats = this.budgetService.getStatistics(
                debt.getReceiverBudgetId());

        assertEquals(BigDecimal.valueOf(302.09),
                debt.getAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(197.91).setScale(2, RoundingMode.HALF_DOWN),
                lenderBudgetStats.getRealBalance().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(422.09).setScale(2, RoundingMode.HALF_DOWN),
                receiverBudgetStats.getRealBalance().setScale(2, RoundingMode.HALF_DOWN));

        RecurringTransaction executed = this.recurringTransactionExecutionService.execute(
                debtRTransaction.getId(),
                null
        );

        assertNotNull(executed);
        assertEquals(101L, executed.getDebtId());
        assertEquals(1, executed.getOccurrences());
        assertFalse(executed.getCompleted());

        debt = this.debtService.findById(101L);
        lenderBudgetStats = this.budgetService.getStatistics(debt.getLenderBudgetId());
        receiverBudgetStats = this.budgetService.getStatistics(debt.getReceiverBudgetId());

        assertEquals(BigDecimal.valueOf(202.09),
                debt.getAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(297.91).setScale(2, RoundingMode.HALF_DOWN),
                lenderBudgetStats.getRealBalance().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(322.09).setScale(2, RoundingMode.HALF_DOWN),
                receiverBudgetStats.getRealBalance().setScale(2, RoundingMode.HALF_DOWN));

        List<Transaction> debtTransactions = this.transactionRepository.findAll().stream()
                .filter(t -> debtRTransaction.getId().equals(t.getRecurringTransactionId()))
                .toList();
        assertEquals(2, debtTransactions.size());

        Transaction receiverTx = debtTransactions.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .findFirst()
                .orElseThrow();
        Transaction lenderTx = debtTransactions.stream()
                .filter(t -> t.getType() == TransactionType.INCOME)
                .findFirst()
                .orElseThrow();

        assertEquals(1001L, receiverTx.getBudgetId());
        assertEquals(101L, receiverTx.getDebtId());
        assertEquals(BigDecimal.valueOf(100), receiverTx.getAmount());
        assertEquals("Recurring debt payment", receiverTx.getComment());
        assertEquals(1001L, receiverTx.getCategoryId());
        assertEquals(1, receiverTx.getTags().size());
        assertEquals(1001L, receiverTx.getTags().getFirst().getId());

        assertEquals(1002L, lenderTx.getBudgetId());
        assertEquals(101L, lenderTx.getDebtId());
        assertEquals(BigDecimal.valueOf(100), lenderTx.getAmount());
        assertEquals("Recurring debt payment", lenderTx.getComment());
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testExecute_withDebtAttachedAndOverride_shouldApplyOverrideAndCompleteWhenPaid() {
        CreateRecurringTransactionDto createDto = new CreateRecurringTransactionDto();
        createDto.setBudgetId(1001L);
        createDto.setDebtId(101L);
        createDto.setType(TransactionType.EXPENSE);
        createDto.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        createDto.setCategoryId(1001L);
        createDto.setAutoExecute(false);
        createDto.setIncludeInBalance(false);
        createDto.setAmount(BigDecimal.valueOf(100));

        RecurringTransaction debtRTransaction = this.rTransactionService.create(createDto);

        CreateTransactionDto overrideDto = new CreateTransactionDto();
        overrideDto.setBudgetId(1001L);
        overrideDto.setCategoryId(1001L);
        overrideDto.setType(TransactionType.EXPENSE);
        overrideDto.setAmount(BigDecimal.valueOf(150));
        overrideDto.setComment("Overridden debt payment");
        overrideDto.setTagIds(List.of(1001L));

        RecurringTransaction executed = this.recurringTransactionExecutionService.execute(
                debtRTransaction.getId(),
                overrideDto
        );

        assertFalse(executed.getCompleted());
        assertEquals(1, executed.getOccurrences());

        Debt debt = this.debtService.findById(101L);
        assertEquals(BigDecimal.valueOf(152.09),
                debt.getAmount().setScale(2, RoundingMode.HALF_DOWN));

        // Execute again with override amount (200) larger than remaining debt (152.09)
        overrideDto.setAmount(BigDecimal.valueOf(200));
        executed = this.recurringTransactionExecutionService.execute(
                debtRTransaction.getId(),
                overrideDto
        );

        assertTrue(executed.getCompleted());
        assertEquals(2, executed.getOccurrences());

        debt = this.debtService.findById(101L);
        assertEquals(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_DOWN),
                debt.getAmount().setScale(2, RoundingMode.HALF_DOWN));

        BigDecimal lendedAmount = this.transactionRepository.sumDebtAmountByBudgetIdAndTypeOfNonRevised(
                1001L, TransactionType.EXPENSE);
        BigDecimal receivedAmount = this.transactionRepository.sumDebtAmountByBudgetIdAndTypeOfNonRevised(
                1002L, TransactionType.INCOME);

        assertEquals(BigDecimal.valueOf(302.09), lendedAmount.setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(302.09),
                receivedAmount.setScale(2, RoundingMode.HALF_DOWN));

        // Executing again after completion should throw ERR_0016
        AssertUtil.assertApiException(
                ApiErrorCode.ERR_0016,
                () -> this.recurringTransactionExecutionService.execute(
                        debtRTransaction.getId(),
                        overrideDto
                )
        );
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testExecute_withDebtAttached_amountBiggerThanRealBalance_shouldThrowException() {
        // Reduce budget 1001 realBalance (422.09 -> 22.09)
        CreateTransactionServiceDto expenseDto = new CreateTransactionServiceDto();
        expenseDto.setAmount(BigDecimal.valueOf(400));
        expenseDto.setType(TransactionType.EXPENSE);
        expenseDto.setBudgetId(1001L);
        this.transactionService.create(expenseDto, 1L);

        CreateRecurringTransactionDto createDto = new CreateRecurringTransactionDto();
        createDto.setBudgetId(1001L);
        createDto.setDebtId(101L);
        createDto.setType(TransactionType.EXPENSE);
        createDto.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        createDto.setCategoryId(1001L);
        createDto.setAutoExecute(false);
        createDto.setIncludeInBalance(false);
        createDto.setAmount(BigDecimal.valueOf(100));

        RecurringTransaction debtRTransaction = this.rTransactionService.create(createDto);

        AssertUtil.assertApiException(
                ApiErrorCode.ERR_0014,
                () -> this.recurringTransactionExecutionService.execute(
                        debtRTransaction.getId(),
                        null
                )
        );
    }

    @Test
    @Transactional
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testExecute_withDebtAttached_userNotPermittedOnOtherDebtBudget_shouldThrowException() {
        CreateRecurringTransactionDto createDto = new CreateRecurringTransactionDto();
        createDto.setBudgetId(1001L);
        createDto.setDebtId(101L);
        createDto.setType(TransactionType.EXPENSE);
        createDto.setRecurringRule("FREQ=DAILY;INTERVAL=1");
        createDto.setCategoryId(1001L);
        createDto.setAutoExecute(false);
        createDto.setIncludeInBalance(false);
        createDto.setAmount(BigDecimal.valueOf(50));

        RecurringTransaction debtRTransaction = this.rTransactionService.create(createDto);

        // User 2 is participant on budget 1001 (Viewer), not permitted on lender budget 1002
        AssertUtil.assertApiException(
                ApiErrorCode.ERR_0025,
                () -> this.recurringTransactionExecutionService.execute(
                        debtRTransaction.getId(),
                        null
                )
        );
    }

}
