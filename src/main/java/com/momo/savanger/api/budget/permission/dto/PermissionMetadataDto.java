package com.momo.savanger.api.budget.permission.dto;

import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetRolePreset;
import java.util.List;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PermissionMetadataDto {

    private List<PermissionDefinitionDto> permissions;

    private List<RolePresetDefinitionDto> presets;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermissionDefinitionDto {

        private BudgetPermission permission;
        private BudgetPermission parent;
        private String group;
        private String label;
        private String description;
        private boolean assignable;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RolePresetDefinitionDto {

        private BudgetRolePreset preset;
        private String label;
        private String description;
        private boolean assignable;
        private Set<BudgetPermission> permissions;
        private Set<BudgetPermission> effectivePermissions;
    }
}
