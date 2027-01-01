package com.momo.savanger.api.budget.permission.dto;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetRolePreset;
import com.momo.savanger.api.transaction.TransactionType;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetAccessDto {

    private boolean owner;

    private BudgetRolePreset rolePreset;

    private Set<BudgetPermission> permissions;

    private Set<BudgetPermission> effectivePermissions;

    private Set<Long> allowedCategoryIds;

    private Set<TransactionType> allowedTransactionTypes;
}
