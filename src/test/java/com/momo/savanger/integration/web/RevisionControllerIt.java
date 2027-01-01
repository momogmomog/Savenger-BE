package com.momo.savanger.integration.web;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.budget.dto.BudgetStatistics;
import com.momo.savanger.api.debt.CreateDebtDto;
import com.momo.savanger.api.debt.DebtService;
import com.momo.savanger.api.prepayment.CreatePrepaymentDto;
import com.momo.savanger.api.prepayment.PrepaymentService;
import com.momo.savanger.api.revision.CreateRevisionDto;
import com.momo.savanger.api.revision.Revision;
import com.momo.savanger.api.revision.RevisionQuery;
import com.momo.savanger.api.revision.RevisionRepository;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.transaction.TransactionType;
import com.momo.savanger.api.transaction.dto.CreateTransactionServiceDto;
import com.momo.savanger.api.transaction.recurring.CreateRecurringTransactionDto;
import com.momo.savanger.api.util.PageQuery;
import com.momo.savanger.api.util.SortDirection;
import com.momo.savanger.api.util.SortQuery;
import com.momo.savanger.constants.Endpoints;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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
@Sql("classpath:/sql/tag-it-data.sql")
@Sql("classpath:/sql/category-it-data.sql")
@Sql("classpath:/sql/transaction-it-data.sql")
@Sql("classpath:/sql/transactions_tags-it-data.sql")
@Sql("classpath:/sql/revision-it-data.sql")
@Sql(value = "classpath:/sql/del-revision-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-transactions_tags-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/prepayment/del-recurring_transaction-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-prepayment-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/debt/del-debt-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-category-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-tag-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-budget-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
@Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
public class RevisionControllerIt extends BaseControllerIt {

    @Autowired
    private RevisionRepository revisionRepository;

    @Autowired
    private BudgetService budgetService;

    @Autowired
    private DebtService debtService;

    @Autowired
    private PrepaymentService prepaymentService;

    @Autowired
    private TransactionService transactionService;

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_validPayload_shouldCreateRevision() throws Exception {
        assertEquals(1, revisionRepository.findAll().size());

        CreateRevisionDto dto = new CreateRevisionDto();

        dto.setBalance(BigDecimal.valueOf(54.33));
        dto.setBudgetId(1001L);
        dto.setComment("test");

        super.postOK(Endpoints.REVISIONS, dto);

        assertEquals(2, revisionRepository.findAll().size());
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_invalidPayload() throws Exception {
        CreateRevisionDto dto = new CreateRevisionDto();

        String text =
                "Text messaging, or texting, is the act of composing and sending electronic messages, typically consisting of alphabetic and numeric characters, between two or more users of mobile phones, tablet computers, smartwatches, desktops/laptops, or another type of compatible computer. Text messages may be sent over a cellular network or may also be sent via satellite or Internet connection.\n"
                        + "\n"
                        + "The term originally referred to messages sent using the Short Message Service (SMS) on mobile devices. It has grown beyond alphanumeric text to include multimedia messages using the Multimedia Messaging Service (MMS) and Rich Communication Services (RCS), which can contain digital images, videos, and sound content, as well as ideograms known as emoji (happy faces, sad faces, and other icons), and on various instant messaging apps. Text messaging has been an extremely popular medium of communication since the turn of the century and has also influenced changes in society.";

        super.post(Endpoints.REVISIONS,
                dto,
                HttpStatus.BAD_REQUEST,
                jsonPath(
                        "fieldErrors.length()", is(1)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"budgetId\" && @.constraintName == \"NotNull\")]").exists()
        );

        dto.setBudgetId(1001L);
        dto.setBalance(BigDecimal.valueOf(-32.33));

        super.post(Endpoints.REVISIONS,
                dto,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(1)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"balance\" && @.constraintName == \"ValidRevisionBalance\")]").exists()
        );

        dto.setBalance(BigDecimal.valueOf(3.21));
        dto.setComment(text);

        super.post(Endpoints.REVISIONS,
                dto,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(1)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"comment\" && @.constraintName == \"Length\")]").exists()
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetRevision_validId_shouldReturnRevision() throws Exception {
        super.pathVariables.add(7001L);

        super.getOK(
                Endpoints.REVISION,
                jsonPath("$.id", is(7001)),
                jsonPath("$.budgetId", is(1001)),
                jsonPath("$.balance", is(32.32)),
                jsonPath("$.expensesAmount", is(12.21)),
                jsonPath("$.earningsAmount", is(32.23)),
                jsonPath("$.comment", is("budget hrana"))
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testGetRevision_unauthorizedUser_shouldReturnForbidden() throws Exception {
        super.pathVariables.add(7001L);

        super.get(
                Endpoints.REVISION,
                HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025"))
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetRevision_nonExistentId_shouldReturnNotFound() throws Exception {
        super.pathVariables.add(99999L);

        super.get(
                Endpoints.REVISION,
                HttpStatus.NOT_FOUND,
                jsonPath("$.errorCode", is("ERR_0012"))
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testSearchRevisions_validQuery_shouldReturnPagedRevisions() throws Exception {
        final RevisionQuery query = new RevisionQuery();
        query.setBudgetId(1001L);
        query.setPage(new PageQuery(0, 10));
        query.setSort(new SortQuery("revisionDate", SortDirection.DESC));

        super.postOK(
                Endpoints.REVISIONS_SEARCH,
                query,
                jsonPath("$.content", hasSize(1)),
                jsonPath("$.content[0].id", is(7001)),
                jsonPath("$.content[0].budgetId", is(1001)),
                jsonPath("$.page.totalElements", is(1))
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testSearchRevisions_withCommentFilter_shouldFilterResults() throws Exception {
        final RevisionQuery query = new RevisionQuery();
        query.setBudgetId(1001L);
        query.setComment("hrana");
        query.setPage(new PageQuery(0, 10));
        query.setSort(new SortQuery("id", SortDirection.DESC));

        super.postOK(
                Endpoints.REVISIONS_SEARCH,
                query,
                jsonPath("$.content", hasSize(1)),
                jsonPath("$.content[0].id", is(7001))
        );

        query.setComment("non-matching");

        super.postOK(
                Endpoints.REVISIONS_SEARCH,
                query,
                jsonPath("$.content", hasSize(0))
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testSearchRevisions_unauthorizedBudget_shouldFail() throws Exception {
        final RevisionQuery query = new RevisionQuery();
        query.setBudgetId(1001L);
        query.setPage(new PageQuery(0, 10));
        query.setSort(new SortQuery("id", SortDirection.DESC));

        super.post(
                Endpoints.REVISIONS_SEARCH,
                query,
                HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025"))
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_negativeTheoreticalBalanceWithReceivedDebt_positiveRealBalance_shouldSucceed()
            throws Exception {
        this.createDebt(1002L, 1001L, new BigDecimal("200.00"));

        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);
        dto.setBalance(new BigDecimal("-150.00"));
        dto.setComment("negative theoretical, positive real");

        super.postOK(
                Endpoints.REVISIONS,
                dto,
                jsonPath("$.budgetId", is(1001)),
                jsonPath("$.balance", is(-150.0)),
                jsonPath("$.debtReceivedAmount", is(200.0))
        );

        Budget updatedBudget = this.budgetService.findById(1001L);
        assertEquals(0, new BigDecimal("-150.00").compareTo(updatedBudget.getBalance()));

        BudgetStatistics statsAfter = this.budgetService.getStatistics(1001L);
        assertEquals(0, new BigDecimal("50.00").compareTo(statsAfter.getRealBalance()));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_negativeTheoreticalBalanceWithReceivedDebt_exactZeroRealBalance_shouldSucceed()
            throws Exception {
        this.createDebt(1002L, 1001L, new BigDecimal("200.00"));

        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);
        dto.setBalance(new BigDecimal("-200.00"));

        super.postOK(
                Endpoints.REVISIONS,
                dto,
                jsonPath("$.balance", is(-200.0))
        );

        BudgetStatistics statsAfter = this.budgetService.getStatistics(1001L);
        assertEquals(0, BigDecimal.ZERO.compareTo(statsAfter.getRealBalance()));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_negativeTheoreticalBalanceWithReceivedDebt_negativeRealBalance_shouldFail()
            throws Exception {
        this.createDebt(1002L, 1001L, new BigDecimal("200.00"));

        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);
        dto.setBalance(new BigDecimal("-200.01"));

        super.post(
                Endpoints.REVISIONS,
                dto,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(1)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"balance\" && @.constraintName == \"ValidRevisionBalance\")]").exists()
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_positiveTheoreticalBalanceWithLentDebtAndPrepayment_shouldValidateRealBalance()
            throws Exception {
        // Budget 1001 lends 100 to 1002 and prepays 80 -> realBalance = balance - 180
        this.createDebt(1001L, 1002L, new BigDecimal("100.00"));
        this.createPrepayment(1001L, new BigDecimal("80.00"));

        // Theoretical balance 150 is positive, but resulting real balance is -30 -> rejected
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);
        dto.setBalance(new BigDecimal("150.00"));

        super.post(
                Endpoints.REVISIONS,
                dto,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(1)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"balance\" && @.constraintName == \"ValidRevisionBalance\")]").exists()
        );

        // Theoretical balance 180 yields resulting real balance 0 -> allowed
        dto.setBalance(new BigDecimal("180.00"));

        super.postOK(
                Endpoints.REVISIONS,
                dto,
                jsonPath("$.balance", is(180.0))
        );

        BudgetStatistics statsAfter = this.budgetService.getStatistics(1001L);
        assertEquals(0, BigDecimal.ZERO.compareTo(statsAfter.getRealBalance()));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_withoutDtoBalance_negativeTheoreticalButPositiveRealBalance_shouldSucceed()
            throws Exception {
        // Budget 1001 starts at theoretical 518; borrow 200 (real=718), spend 700 -> balance=-182, real=+18
        this.createDebt(1002L, 1001L, new BigDecimal("200.00"));
        this.createExpense(1001L, new BigDecimal("700.00"));

        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);

        super.postOK(
                Endpoints.REVISIONS,
                dto,
                jsonPath("$.balance", is(-182.0))
        );

        Revision created = this.revisionRepository.findAll().stream()
                .filter(r -> !Long.valueOf(7001L).equals(r.getId()))
                .findFirst()
                .orElseThrow();
        assertNull(created.getCompensationAmount());

        BudgetStatistics statsAfter = this.budgetService.getStatistics(1001L);
        assertEquals(0, new BigDecimal("18.00").compareTo(statsAfter.getRealBalance()));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testCreate_withoutDtoBalance_negativeRealBalance_shouldFail() throws Exception {
        // Budget 1001 has balance 518 and realBalance 518; spend 600 -> realBalance = -82
        this.createExpense(1001L, new BigDecimal("600.00"));

        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);

        super.post(
                Endpoints.REVISIONS,
                dto,
                HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.length()", is(1)),
                jsonPath(
                        "fieldErrors.[?(@.field == \"balance\" && @.constraintName == \"ValidRevisionBalance\")]").exists()
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.SECOND_USER_USERNAME)
    public void testCreate_unauthorizedUserWithNegativeBalance_shouldReturnForbiddenNotBadRequest()
            throws Exception {
        CreateRevisionDto dto = new CreateRevisionDto();
        dto.setBudgetId(1001L);
        dto.setBalance(new BigDecimal("-500.00"));

        super.post(
                Endpoints.REVISIONS,
                dto,
                HttpStatus.FORBIDDEN,
                jsonPath("$.errorCode", is("ERR_0025"))
        );
    }

    private void createDebt(Long lenderId, Long receiverId, BigDecimal amount) {
        CreateDebtDto debtDto = new CreateDebtDto();
        debtDto.setLenderBudgetId(lenderId);
        debtDto.setReceiverBudgetId(receiverId);
        debtDto.setDebtAmount(amount);
        this.debtService.create(debtDto);
    }

    private void createPrepayment(Long budgetId, BigDecimal amount) {
        CreateRecurringTransactionDto rtDto = new CreateRecurringTransactionDto();
        rtDto.setType(TransactionType.EXPENSE);
        rtDto.setBudgetId(budgetId);
        rtDto.setAmount(amount);
        rtDto.setStartFrom(LocalDateTime.now());
        rtDto.setAutoExecute(false);
        rtDto.setIncludeInBalance(false);
        rtDto.setRecurringRule("FREQ=DAILY;INTERVAL=1");

        CreatePrepaymentDto prepaymentDto = new CreatePrepaymentDto();
        prepaymentDto.setAmount(amount);
        prepaymentDto.setName("Prepaid item");
        prepaymentDto.setBudgetId(budgetId);
        prepaymentDto.setPaidUntil(LocalDateTime.now().plusMonths(3));
        prepaymentDto.setRecurringTransaction(rtDto);

        this.prepaymentService.create(prepaymentDto);
    }

    private void createExpense(Long budgetId, BigDecimal amount) {
        CreateTransactionServiceDto txDto = new CreateTransactionServiceDto();
        txDto.setType(TransactionType.EXPENSE);
        txDto.setBudgetId(budgetId);
        txDto.setAmount(amount);
        this.transactionService.create(txDto, 1L);
    }
}
