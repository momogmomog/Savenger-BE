package com.momo.savanger.api.budget.dto;

import com.momo.savanger.api.budget.Budget;
import java.math.BigDecimal;
import lombok.Data;

@Data
public class BudgetStatistics {

    private Budget budget;

    private BigDecimal balance;

    private BigDecimal expensesAmount;

    private BigDecimal earningsAmount;

    private BigDecimal debtLendedAmount;

    private BigDecimal debtReceivedAmount;

    private BigDecimal prepaymentsAmount;

    private BigDecimal realBalance;

    public BigDecimal calculateRealBalance() {
        return this.calculateRealBalanceFor(this.getBalance());
    }

    public BigDecimal calculateRealBalanceFor(BigDecimal targetBalance) {
        final BigDecimal base = targetBalance != null ? targetBalance : BigDecimal.ZERO;
        final BigDecimal received = this.debtReceivedAmount != null
                ? this.debtReceivedAmount
                : BigDecimal.ZERO;
        final BigDecimal lended = this.debtLendedAmount != null
                ? this.debtLendedAmount
                : BigDecimal.ZERO;
        final BigDecimal prepayments = this.prepaymentsAmount != null
                ? this.prepaymentsAmount
                : BigDecimal.ZERO;

        return base
                .add(received)
                .subtract(lended)
                .subtract(prepayments);
    }

    public BigDecimal calculateResultingRealBalance(BigDecimal targetBalance) {
        if (targetBalance != null) {
            return this.calculateRealBalanceFor(targetBalance);
        }
        if (this.realBalance != null) {
            return this.realBalance;
        }
        return this.calculateRealBalanceFor(this.balance);
    }

    public boolean isRealBalanceNonNegative(BigDecimal targetBalance) {
        return this.calculateResultingRealBalance(targetBalance).compareTo(BigDecimal.ZERO) >= 0;
    }
}
