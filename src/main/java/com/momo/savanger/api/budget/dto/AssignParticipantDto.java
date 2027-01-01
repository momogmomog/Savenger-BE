package com.momo.savanger.api.budget.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.constraints.AssignParticipantValidation;
import com.momo.savanger.api.budget.converter.ValidBudgetConverter;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetRolePreset;
import com.momo.savanger.constraints.NotNull;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@AssignParticipantValidation(requireUserAssigned = false)
public class AssignParticipantDto implements IAssignParticipantDto {

    @NotNull
    private Long participantId;

    @NotNull
    @JsonProperty("budgetId")
    @ValidBudgetConverter
    private Budget budgetRef;

    private BudgetRolePreset rolePreset;

    private Set<BudgetPermission> permissions;

    private Set<Long> allowedCategoryIds;

    public AssignParticipantDto(Long participantId, Budget budgetRef) {
        this.participantId = participantId;
        this.budgetRef = budgetRef;
    }
}
