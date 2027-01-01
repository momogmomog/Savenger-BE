package com.momo.savanger.api.budget.permission.dto;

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
public class UpdateParticipantPermissionsDto {

    @NotNull
    private Long budgetId;

    @NotNull
    private Long participantId;

    private BudgetRolePreset rolePreset;

    private Set<BudgetPermission> permissions;

    private Set<Long> allowedCategoryIds;
}
