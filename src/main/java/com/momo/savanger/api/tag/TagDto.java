package com.momo.savanger.api.tag;

import com.momo.savanger.api.transaction.TransactionType;
import java.math.BigDecimal;
import lombok.Data;

@Data
public class TagDto {

    private Long id;

    private String tagName;

    private BigDecimal budgetCap;

    private Long budgetId;

    private Boolean active;

    private TransactionType transactionType;

}
