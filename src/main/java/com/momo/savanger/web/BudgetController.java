package com.momo.savanger.web;

import com.momo.savanger.api.budget.Budget;
import com.momo.savanger.api.budget.BudgetMapper;
import com.momo.savanger.api.budget.BudgetService;
import com.momo.savanger.api.budget.constraints.CanAccessBudget;
import com.momo.savanger.api.budget.dto.AssignParticipantDto;
import com.momo.savanger.api.budget.dto.BudgetFullDto;
import com.momo.savanger.api.budget.dto.BudgetSearchQuery;
import com.momo.savanger.api.budget.dto.BudgetSimpleDto;
import com.momo.savanger.api.budget.dto.BudgetStatistics;
import com.momo.savanger.api.budget.dto.BudgetStatisticsDto;
import com.momo.savanger.api.budget.dto.CreateBudgetDto;
import com.momo.savanger.api.budget.dto.UnassignParticipantDto;
import com.momo.savanger.api.budget.dto.UpdateBudgetDto;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.budget.permission.dto.PermissionMetadataDto;
import com.momo.savanger.api.budget.permission.dto.UpdateParticipantPermissionsDto;
import com.momo.savanger.api.user.User;
import com.momo.savanger.constants.Endpoints;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@PreAuthorize("isFullyAuthenticated()")
public class BudgetController {

    private final BudgetService budgetService;

    private final BudgetMapper budgetMapper;

    private final BudgetPermissionService budgetPermissionService;

    @GetMapping(Endpoints.PERMISSIONS_METADATA)
    public PermissionMetadataDto getPermissionsMetadata() {
        return this.budgetPermissionService.getMetadata();
    }

    @PostMapping(Endpoints.BUDGETS)
    public BudgetFullDto create(@Valid @RequestBody CreateBudgetDto createBudgetDto,
            @AuthenticationPrincipal User user) {
        final Budget budget = this.budgetService.create(createBudgetDto, user.getId());
        return this.toEnrichedBudgetFullDto(budget, user);
    }

    @PutMapping(Endpoints.BUDGET)
    public BudgetFullDto edit(
            @PathVariable("id") @CanAccessBudget(
                    onlyEnabled = false,
                    permission = BudgetPermission.EDIT_BUDGET
            ) Long budgetId,
            @Valid @RequestBody UpdateBudgetDto updateBudgetDto,
            @AuthenticationPrincipal User user) {
        this.budgetService.update(updateBudgetDto, budgetId);
        return this.toEnrichedBudgetFullDto(this.budgetService.findByIdFetchAll(budgetId), user);
    }

    @GetMapping(Endpoints.BUDGET)
    public BudgetFullDto getBudget(
            @PathVariable("id") @CanAccessBudget(onlyEnabled = false) Long budgetId,
            @AuthenticationPrincipal User user) {
        return this.toEnrichedBudgetFullDto(this.budgetService.findByIdFetchAll(budgetId), user);
    }

    @GetMapping(Endpoints.BUDGET_STATISTICS)
    public BudgetStatisticsDto getBudgetStatistics(
            @PathVariable("id") @CanAccessBudget Long budgetId,
            @AuthenticationPrincipal User user) {
        final BudgetStatistics stats = this.budgetService.getStatisticsFetchAll(budgetId);
        final BudgetStatisticsDto dto = this.budgetMapper.toStatisticsDto(stats);
        this.budgetPermissionService.enrichBudgetFullDto(dto.getBudget(), stats.getBudget(), user);
        return dto;
    }

    @PostMapping(Endpoints.PARTICIPANTS)
    public BudgetFullDto assignParticipants(
            @PathVariable @CanAccessBudget(permission = BudgetPermission.MANAGE_PARTICIPANTS) Long id,
            @Valid @RequestBody AssignParticipantDto dto,
            @AuthenticationPrincipal User user) {

        if (!id.equals(dto.getBudgetRef().getId())) {
            throw ApiException.with(ApiErrorCode.ERR_0001);
        }
        this.budgetService.addParticipant(dto);
        return this.toEnrichedBudgetFullDto(this.budgetService.findByIdFetchAll(id), user);
    }

    @PutMapping(Endpoints.PARTICIPANTS)
    public BudgetFullDto updateParticipantPermissions(
            @PathVariable @CanAccessBudget(permission = BudgetPermission.MANAGE_PARTICIPANTS) Long id,
            @Valid @RequestBody UpdateParticipantPermissionsDto dto,
            @AuthenticationPrincipal User user) {

        if (!id.equals(dto.getBudgetId())) {
            throw ApiException.with(ApiErrorCode.ERR_0001);
        }
        this.budgetService.updateParticipantPermissions(dto);
        return this.toEnrichedBudgetFullDto(this.budgetService.findByIdFetchAll(id), user);
    }

    @DeleteMapping(Endpoints.PARTICIPANTS)
    public BudgetFullDto unassignParticipants(
            @PathVariable @CanAccessBudget(permission = BudgetPermission.MANAGE_PARTICIPANTS) Long id,
            @Valid @RequestBody UnassignParticipantDto dto,
            @AuthenticationPrincipal User user) {

        if (!id.equals(dto.getBudgetRef().getId())) {
            throw ApiException.with(ApiErrorCode.ERR_0001);
        }
        this.budgetService.deleteParticipant(dto);
        return this.toEnrichedBudgetFullDto(this.budgetService.findByIdFetchAll(id), user);
    }

    @PostMapping(Endpoints.BUDGET_SEARCH)
    public PagedModel<BudgetSimpleDto> searchBudget(
            @Valid @RequestBody BudgetSearchQuery query,
            @AuthenticationPrincipal User user) {

        return new PagedModel<>(this.budgetService
                .searchBudget(query, user)
                .map(budget -> this.budgetPermissionService.enrichBudgetSimpleDto(
                        this.budgetMapper.toBudgetSearchResponseDto(budget),
                        budget,
                        user
                )));
    }

    private BudgetFullDto toEnrichedBudgetFullDto(Budget budget, User user) {
        return this.budgetPermissionService.enrichBudgetFullDto(
                this.budgetMapper.toBudgetDto(budget),
                budget,
                user
        );
    }

}
