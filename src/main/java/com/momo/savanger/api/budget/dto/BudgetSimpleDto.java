package com.momo.savanger.api.budget.dto;

import com.momo.savanger.api.budget.permission.dto.BudgetAccessDto;
import com.momo.savanger.converter.DateTimeConverter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class BudgetSimpleDto {

    private Long id;

    private String budgetName;

    private String recurringRule;

    @DateTimeConverter
    private LocalDateTime dateStarted;

    @DateTimeConverter
    private LocalDateTime dueDate;

    private Boolean active;

    private BigDecimal balance;

    private BigDecimal budgetCap;

    private Boolean autoRevise;

    private Long ownerId;

    private Boolean accessible = true;

    private BudgetAccessDto currentUserAccess;

    public static BudgetSimpleDto sanitized(Long id, String budgetName) {
        final BudgetSimpleDto dto = new BudgetSimpleDto();
        dto.setId(id);
        dto.setBudgetName(budgetName);
        dto.setAccessible(false);
        return dto;
    }
}
