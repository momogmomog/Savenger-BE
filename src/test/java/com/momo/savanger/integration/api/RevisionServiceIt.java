package com.momo.savanger.integration.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.budget.dto.BudgetStatistics;
import com.momo.savanger.api.debt.CreateDebtDto;
import com.momo.savanger.api.debt.DebtService;
import com.momo.savanger.api.revision.CreateRevisionDto;
import com.momo.savanger.api.revision.Revision;
import com.momo.savanger.api.revision.RevisionRepository;
import com.momo.savanger.api.revision.RevisionService;
import com.momo.savanger.api.transaction.Transaction;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.dto.CreateTransactionServiceDto;
import com.momo.savanger.api.transaction.dto.TransactionSearchQuery;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.UserService;
import com.momo.savanger.api.util.PageQuery;
import com.momo.savanger.api.util.SortDirection;
import com.momo.savanger.api.util.SortQuery;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import com.momo.savanger.integration.web.Constants;
import com.momo.savanger.integration.web.WithLocalMockedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.data.domain.Page;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Sql("classpath:/sql/user-it-data.sql")
@Sql("classpath:/sql/budget-it-data.sql")
@Sql("classpath:/sql/tag-it-data.sql")
@Sql("classpath:/sql/category-it-data.sql")
@Sql("classpath:/sql/transaction-it-data.sql")
@Sql("classpath:/sql/transactions_tags-it-data.sql")
@Sql("classpath:/sql/revision-it-data.sql")
@Sql(value = "classpath:/sql/del-revision-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-transactions_tags-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/debt/del-debt-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-category-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-tag-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-budget-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
public class RevisionServiceIt {

    @Autowired
    private RevisionService revisionService;

    @Autowired
    private RevisionRepository revisionRepository;

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private DebtService debtService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    UserService userService;

    @Test
    public void testCreate_lessDtoBalance_shouldCreateRevision() {
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBalance(BigDecimal.valueOf(23.32));
        dto.setBudgetId(1001L);

        assertEquals(BigDecimal.valueOf(540).setScale(2, RoundingMode.HALF_DOWN),
                this.transactionService.getEarningsAmount(dto.getBudgetId())
                        .setScale(2, RoundingMode.HALF_DOWN));

        assertEquals(BigDecimal.valueOf(45.00).setScale(2, RoundingMode.HALF_DOWN),
                this.transactionService.getExpensesAmount(dto.getBudgetId())
                        .setScale(2, RoundingMode.HALF_DOWN));

        assertEquals(1, this.revisionRepository.findAll().size());

        Revision revision = this.revisionService.create(dto);

        assertEquals(2, this.revisionRepository.findAll().size());

        Budget budget = this.budgetService.findById(revision.getBudgetId());

        assertEquals(BigDecimal.valueOf(23.32),
                revision.getBalance().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(1001L, revision.getBudgetId());
        assertEquals(budget.getBudgetCap(), revision.getBudgetCap());
        assertEquals(budget.getDateStarted().truncatedTo(ChronoUnit.SECONDS),
                revision.getRevisionDate().truncatedTo(ChronoUnit.SECONDS));
        assertEquals(false, revision.getAutoRevise());
        assertEquals(BigDecimal.valueOf(540).setScale(2, RoundingMode.HALF_DOWN),
                revision.getEarningsAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(45.00).setScale(2, RoundingMode.HALF_DOWN),
                revision.getExpensesAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(-494.68).setScale(2, RoundingMode.HALF_DOWN),
                revision.getCompensationAmount().setScale(2, RoundingMode.HALF_DOWN));
    }

    @Test
    public void testCreate_biggerDtoBalance_shouldCreateRevision() {
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBalance(BigDecimal.valueOf(239.32));
        dto.setBudgetId(1001L);

        assertEquals(1, this.revisionRepository.findAll().size());

        Revision revision = this.revisionService.create(dto);

        assertEquals(2, this.revisionRepository.findAll().size());

        Budget budget = this.budgetService.findById(revision.getBudgetId());

        assertEquals(BigDecimal.valueOf(239.32),
                revision.getBalance().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(1001L, revision.getBudgetId());
        assertEquals(budget.getBudgetCap(), revision.getBudgetCap());
        assertEquals(budget.getDateStarted().truncatedTo(ChronoUnit.SECONDS),
                revision.getRevisionDate().truncatedTo(ChronoUnit.SECONDS));
        assertEquals(false, revision.getAutoRevise());
        assertEquals(BigDecimal.valueOf(540).setScale(2, RoundingMode.HALF_DOWN),
                revision.getEarningsAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(45.00).setScale(2, RoundingMode.HALF_DOWN),
                revision.getExpensesAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(-278.68).setScale(2, RoundingMode.HALF_DOWN),
                revision.getCompensationAmount().setScale(2, RoundingMode.HALF_DOWN));
    }

    @Test
    public void testCreate_withoutDtoBalance_shouldCreateRevision() {
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);

        assertEquals(1, this.revisionRepository.findAll().size());

        Revision revision = this.revisionService.create(dto);

        assertEquals(2, this.revisionRepository.findAll().size());

        Budget budget = this.budgetService.findById(revision.getBudgetId());

        assertEquals(BigDecimal.valueOf(518).setScale(2, RoundingMode.HALF_DOWN),
                revision.getBalance().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(1001L, revision.getBudgetId());
        assertEquals(budget.getBudgetCap(), revision.getBudgetCap());
        assertEquals(budget.getDateStarted().truncatedTo(ChronoUnit.SECONDS),
                revision.getRevisionDate().truncatedTo(ChronoUnit.SECONDS));
        assertEquals(false, revision.getAutoRevise());
        assertEquals(BigDecimal.valueOf(540).setScale(2, RoundingMode.HALF_DOWN),
                revision.getEarningsAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.valueOf(45.00).setScale(2, RoundingMode.HALF_DOWN),
                revision.getExpensesAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertEquals(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_DOWN),
                revision.getPrepaymentsAmount().setScale(2, RoundingMode.HALF_DOWN));
        assertNull(revision.getCompensationAmount());
    }

    @Test
    public void testCreate_sameBalanceDifferentScale_shouldNotCreateCompensation() {
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);
        dto.setBalance(new BigDecimal("518"));

        Revision revision = this.revisionService.create(dto);

        assertEquals(0, BigDecimal.valueOf(518).compareTo(revision.getBalance()));
        assertNull(revision.getCompensationAmount());
    }

    @Test
    public void testCreate_invalidBudgetId_shouldThrowException() {
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(23232L);
        dto.setBalance(BigDecimal.valueOf(434.00));

        assertThrows(
                ApiException.class, () -> this.revisionService.create(dto)
        );
    }

    @Test
    public void testCreate_emptyPayload_shouldThrowException() {
        CreateRevisionDto dto = new CreateRevisionDto();

        assertThrows(
                InvalidDataAccessApiUsageException.class, () -> this.revisionService.create(dto)
        );
    }

    @Test
    public void testCreate_validPayload_shouldReviseAllTransactions() {
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);

        User user = this.userService.getById(1L);

        TransactionSearchQuery query = new TransactionSearchQuery();
        PageQuery pageQuery = new PageQuery(0, 10);
        SortQuery sortQuery = new SortQuery("ds", SortDirection.ASC);

        query.setSort(sortQuery);
        query.setPage(pageQuery);
        query.setBudgetId(dto.getBudgetId());
        query.setRevisionId(7001L);

        Page<Transaction> revisedTransactions = this.transactionService.searchTransactions(query,
                user);

        assertEquals(2, revisedTransactions.getTotalElements());
        assertEquals(7001, revisedTransactions.getContent().getFirst().getRevisionId());
        assertEquals(7001, revisedTransactions.getContent().get(1).getRevisionId());

        Revision revision = this.revisionService.create(dto);

        query.setRevisionId(revision.getId());
        revisedTransactions = this.transactionService.searchTransactions(query, user);

        assertEquals(2, revisedTransactions.getTotalElements());
        assertEquals(revision.getId(), revisedTransactions.getContent().getFirst().getRevisionId());
        assertEquals(revision.getId(), revisedTransactions.getContent().get(1).getRevisionId());

        query.setRevisionId(null);
        revisedTransactions = this.transactionService.searchTransactions(query, user);

        assertEquals(4, revisedTransactions.getTotalElements());
    }

    @Test
    public void testFindById_validId_shouldReturnRevision() {
        Revision revision = this.revisionService.findById(7001L);

        assertEquals(7001L, revision.getId());
    }

    @Test
    public void testFindById_invalidId_shouldThrowException() {
        assertThrows(ApiException.class, () -> this.revisionService.findById(1L));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_negativeTheoreticalWithPositiveRealBalance_shouldCreateRevisionAndCompensate() {
        CreateDebtDto debtDto = new CreateDebtDto();
        debtDto.setLenderBudgetId(1002L);
        debtDto.setReceiverBudgetId(1001L);
        debtDto.setDebtAmount(new BigDecimal("200.00"));
        this.debtService.create(debtDto);

        // Budget 1001 theoretical balance is 518.00; set target theoretical balance to -150.00 (real = +50.00)
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);
        dto.setBalance(new BigDecimal("-150.00"));

        Revision revision = this.revisionService.create(dto);

        assertEquals(0, new BigDecimal("-150.00").compareTo(revision.getBalance()));
        assertEquals(0, new BigDecimal("-668.00").compareTo(revision.getCompensationAmount()));
        assertEquals(0, new BigDecimal("200.00").compareTo(revision.getDebtReceivedAmount()));

        BudgetStatistics statsAfter = this.budgetService.getStatistics(1001L);
        assertEquals(0, new BigDecimal("-150.00").compareTo(statsAfter.getBalance()));
        assertEquals(0, new BigDecimal("50.00").compareTo(statsAfter.getRealBalance()));
    }

    @Test
    public void testCreate_negativeResultingRealBalance_shouldThrowApiException() {
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);
        dto.setBalance(new BigDecimal("-10.00"));

        ApiException ex = assertThrows(ApiException.class, () -> this.revisionService.create(dto));
        assertEquals(ApiErrorCode.ERR_0029, ex.getErrorCode());
    }

    @Test
    public void testCreate_withoutDtoBalanceAndNegativeRealBalance_shouldThrowApiException() {
        CreateTransactionServiceDto expense = new CreateTransactionServiceDto();
        expense.setType(TransactionType.EXPENSE);
        expense.setBudgetId(1001L);
        expense.setAmount(new BigDecimal("600.00"));
        this.transactionService.create(expense, 1L);

        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);

        ApiException ex = assertThrows(ApiException.class, () -> this.revisionService.create(dto));
        assertEquals(ApiErrorCode.ERR_0029, ex.getErrorCode());
    }

}
