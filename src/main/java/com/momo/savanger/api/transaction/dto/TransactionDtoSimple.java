package com.momo.savanger.api.transaction.dto;

import com.momo.savanger.api.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class TransactionDtoSimple {

    private Long id;

    private TransactionType type;

    private BigDecimal amount;

    private LocalDateTime dateCreated;

    private String comment;

    private boolean revised;

    private Long revisionId;

    private Long recurringTransactionId;

    private Long userId;

    private Long debtId;

    private Long categoryId;

    private Long budgetId;

    private Long prepaymentId;

    private Long transferTransactionId;

}
