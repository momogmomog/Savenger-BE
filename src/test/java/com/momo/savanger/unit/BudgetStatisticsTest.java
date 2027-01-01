package com.momo.savanger.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.BudgetRepository;
import com.momo.savanger.api.budget.BudgetServiceImpl;
import com.momo.savanger.api.budget.dto.BudgetStatistics;
import com.momo.savanger.api.debt.DebtRepository;
import com.momo.savanger.api.prepayment.PrepaymentService;
import com.momo.savanger.api.transaction.TransactionService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class BudgetStatisticsTest {

    @Mock
    private TransactionService transactionService;

    @Mock
    private PrepaymentService prepaymentService;

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private DebtRepository debtRepository;

    @InjectMocks
    private BudgetServiceImpl budgetService;

    Budget testBudget;

    @BeforeEach
    void setUp() {
        testBudget = new Budget();
        testBudget.setId(1L);
        testBudget.setBudgetName("test");
        testBudget.setDateStarted(LocalDateTime.now());
        testBudget.setOwnerId(1L);
        testBudget.setBalance(BigDecimal.ZERO);
        testBudget.setBudgetCap(BigDecimal.valueOf(1000));
        testBudget.setActive(true);

        lenient().when(budgetRepository.findById(1L)).thenReturn(Optional.of(testBudget));
    }

    @Test
    public void testBudgetStatistic_empty_shouldReturnZero() {
        Long budgetId = 1L;

        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.ZERO);
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.ZERO);
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.ZERO);

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.ZERO, stats.getEarningsAmount());
        assertEquals(BigDecimal.ZERO, stats.getExpensesAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtLendedAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.ZERO, stats.getPrepaymentsAmount());
        assertEquals(BigDecimal.ZERO, stats.getRealBalance());
        assertEquals(BigDecimal.ZERO, stats.getBalance());
    }

    @Test
    public void testBudgetStatistic_withExpense() {
        Long budgetId = 1L;

        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.ZERO);
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.valueOf(200));
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.ZERO);
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.ZERO);

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.ZERO, stats.getEarningsAmount());
        assertEquals(BigDecimal.valueOf(200), stats.getExpensesAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtLendedAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.ZERO, stats.getPrepaymentsAmount());

        assertEquals(BigDecimal.valueOf(-200), stats.getRealBalance());
        assertEquals(BigDecimal.valueOf(-200), stats.getBalance());
    }

    @Test
    public void testBudgetStatistic_withEarnings() {
        Long budgetId = 1L;

        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.valueOf(1000));
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.ZERO);
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.ZERO);

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(1000), stats.getEarningsAmount());
        assertEquals(BigDecimal.ZERO, stats.getExpensesAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtLendedAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.ZERO, stats.getPrepaymentsAmount());
        assertEquals(BigDecimal.valueOf(1000), stats.getRealBalance());
        assertEquals(BigDecimal.valueOf(1000), stats.getBalance());
    }

    @Test
    public void testBudgetStatistic_withEarningsAndExpenses() {
        Long budgetId = 1L;

        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.valueOf(1000));
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.valueOf(200));
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.ZERO);
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.ZERO);

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(1000), stats.getEarningsAmount());
        assertEquals(BigDecimal.valueOf(200), stats.getExpensesAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtLendedAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.ZERO, stats.getPrepaymentsAmount());
        assertEquals(BigDecimal.valueOf(800), stats.getRealBalance());
        assertEquals(BigDecimal.valueOf(800), stats.getBalance());
    }

    @Test
    public void testBudgetStatistic_withPrepayment() {
        Long budgetId = 1L;

        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.valueOf(1000));
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.valueOf(200));
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.ZERO);
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.valueOf(230));

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(1000), stats.getEarningsAmount());
        assertEquals(BigDecimal.valueOf(200), stats.getExpensesAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtLendedAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.valueOf(230), stats.getPrepaymentsAmount());
        assertEquals(BigDecimal.valueOf(570), stats.getRealBalance());
        assertEquals(BigDecimal.valueOf(800), stats.getBalance());
    }

    @Test
    public void testBudgetStatistic_withPrepaymentAndInitialBalance() {
        Long budgetId = 1L;

        testBudget.setBalance(BigDecimal.valueOf(1000));
        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.valueOf(1000));
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.valueOf(200));
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.ZERO);
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.valueOf(230));

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(1000), stats.getEarningsAmount());
        assertEquals(BigDecimal.valueOf(200), stats.getExpensesAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtLendedAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.valueOf(230), stats.getPrepaymentsAmount());
        assertEquals(BigDecimal.valueOf(1570), stats.getRealBalance());
        assertEquals(BigDecimal.valueOf(1800), stats.getBalance());
    }

    @Test
    public void testBudgetStatistic_withReceivedDebt() {
        Long budgetId = 1L;

        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.valueOf(1000));
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.valueOf(200));
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.ZERO);
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.valueOf(50));
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.valueOf(230));

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(1000), stats.getEarningsAmount());
        assertEquals(BigDecimal.valueOf(200), stats.getExpensesAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtLendedAmount());
        assertEquals(BigDecimal.valueOf(50), stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.valueOf(230), stats.getPrepaymentsAmount());
        assertEquals(BigDecimal.valueOf(620), stats.getRealBalance());
        assertEquals(BigDecimal.valueOf(800), stats.getBalance());
    }

    @Test
    public void testBudgetStatistic_withLendedDebt() {
        Long budgetId = 1L;

        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.valueOf(1000));
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.valueOf(200));
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.valueOf(100));
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.ZERO);
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.valueOf(230));

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(1000), stats.getEarningsAmount());
        assertEquals(BigDecimal.valueOf(200), stats.getExpensesAmount());
        assertEquals(BigDecimal.valueOf(100), stats.getDebtLendedAmount());
        assertEquals(BigDecimal.ZERO, stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.valueOf(230), stats.getPrepaymentsAmount());
        assertEquals(BigDecimal.valueOf(470), stats.getRealBalance());
        assertEquals(BigDecimal.valueOf(800), stats.getBalance());
    }

    @Test
    public void testBudgetStatistic_withReceivedAndLendedDebt() {
        Long budgetId = 1L;

        // Balance: 1000, Real Balance: 1000
        when(transactionService.getEarningsAmount(budgetId)).thenReturn(BigDecimal.valueOf(1000));

        // Balance 800, Real Balance 800
        when(transactionService.getExpensesAmount(budgetId)).thenReturn(BigDecimal.valueOf(200));

        // Balance 800, Real Balance 700
        when(debtRepository.sumDebtsLended(budgetId)).thenReturn(BigDecimal.valueOf(100));

        // Balance 800, Real Balance 750
        when(debtRepository.sumDebtsReceived(budgetId)).thenReturn(BigDecimal.valueOf(50));

        // Balance 800, Real Balance 520
        when(prepaymentService.getRemainingPrepaymentAmountSumByBudgetId(budgetId)).thenReturn(
                BigDecimal.valueOf(230));

        BudgetStatistics stats = budgetService.getStatistics(budgetId);

        assertNotNull(stats);
        assertEquals(BigDecimal.valueOf(1000), stats.getEarningsAmount());
        assertEquals(BigDecimal.valueOf(200), stats.getExpensesAmount());
        assertEquals(BigDecimal.valueOf(100), stats.getDebtLendedAmount());
        assertEquals(BigDecimal.valueOf(50), stats.getDebtReceivedAmount());
        assertEquals(BigDecimal.valueOf(230), stats.getPrepaymentsAmount());
        assertEquals(BigDecimal.valueOf(520), stats.getRealBalance());
        assertEquals(BigDecimal.valueOf(800), stats.getBalance());
    }

    @Test
    public void testIsRealBalanceNonNegative_negativeBalanceWithReceivedDebt_positiveRealBalance() {
        BudgetStatistics stats = new BudgetStatistics();
        stats.setBalance(new BigDecimal("-15511.13"));
        stats.setDebtReceivedAmount(new BigDecimal("15871.39"));
        stats.setDebtLendedAmount(BigDecimal.ZERO);
        stats.setPrepaymentsAmount(BigDecimal.ZERO);
        stats.setRealBalance(stats.calculateRealBalanceFor(stats.getBalance()));

        assertEquals(new BigDecimal("360.26"), stats.getRealBalance());
        assertTrue(stats.isRealBalanceNonNegative(new BigDecimal("-15511.13")));
        assertTrue(stats.isRealBalanceNonNegative(null));
        assertEquals(BigDecimal.ZERO.setScale(2),
                stats.calculateResultingRealBalance(new BigDecimal("-15871.39")));
        assertTrue(stats.isRealBalanceNonNegative(new BigDecimal("-15871.39")));
        assertFalse(stats.isRealBalanceNonNegative(new BigDecimal("-15871.40")));
    }

    @Test
    public void testIsRealBalanceNonNegative_positiveBalanceWithLentDebtAndPrepayments() {
        BudgetStatistics stats = new BudgetStatistics();
        stats.setBalance(new BigDecimal("100.00"));
        stats.setDebtReceivedAmount(BigDecimal.ZERO);
        stats.setDebtLendedAmount(new BigDecimal("60.00"));
        stats.setPrepaymentsAmount(new BigDecimal("50.00"));
        stats.setRealBalance(stats.calculateRealBalanceFor(stats.getBalance()));

        assertEquals(new BigDecimal("-10.00"), stats.getRealBalance());
        assertFalse(stats.isRealBalanceNonNegative(null));
        assertFalse(stats.isRealBalanceNonNegative(new BigDecimal("100.00")));
        assertFalse(stats.isRealBalanceNonNegative(new BigDecimal("109.99")));
        assertTrue(stats.isRealBalanceNonNegative(new BigDecimal("110.00")));
        assertTrue(stats.isRealBalanceNonNegative(new BigDecimal("125.00")));
    }

    @Test
    public void testIsRealBalanceNonNegative_mixedDebtsAndPrepayments() {
        BudgetStatistics stats = new BudgetStatistics();
        stats.setBalance(new BigDecimal("-50.00"));
        stats.setDebtReceivedAmount(new BigDecimal("200.00"));
        stats.setDebtLendedAmount(new BigDecimal("50.00"));
        stats.setPrepaymentsAmount(new BigDecimal("30.00"));
        stats.setRealBalance(stats.calculateRealBalanceFor(stats.getBalance()));

        // Net domain offset is +200 - 50 - 30 = +120
        assertEquals(new BigDecimal("70.00"), stats.getRealBalance());
        assertTrue(stats.isRealBalanceNonNegative(new BigDecimal("-120.00")));
        assertFalse(stats.isRealBalanceNonNegative(new BigDecimal("-120.01")));
        assertTrue(stats.isRealBalanceNonNegative(new BigDecimal("-50.00")));
        assertTrue(stats.isRealBalanceNonNegative(null));
    }

    @Test
    public void testCalculateRealBalanceFor_nullFieldsHandledAsZero() {
        BudgetStatistics stats = new BudgetStatistics();

        assertEquals(BigDecimal.ZERO, stats.calculateRealBalanceFor(null));
        assertEquals(BigDecimal.ZERO, stats.calculateResultingRealBalance(null));
        assertTrue(stats.isRealBalanceNonNegative(null));
        assertFalse(stats.isRealBalanceNonNegative(new BigDecimal("-0.01")));
        assertTrue(stats.isRealBalanceNonNegative(BigDecimal.ZERO));
    }
}
