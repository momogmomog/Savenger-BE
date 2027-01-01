package com.momo.savanger.api.budget.dto;

import com.momo.savanger.api.budget.permission.dto.BudgetAccessDto;
import com.momo.savanger.api.budget.permission.dto.BudgetParticipantDto;
import com.momo.savanger.converter.DateTimeConverter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class BudgetFullDto {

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

    private List<BudgetParticipantDto> participants;

    private BudgetAccessDto currentUserAccess;
}
