package com.momo.savanger.web;

import com.momo.savanger.api.budget.dto.BudgetSimpleDto;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.debt.CreateDebtDto;
import com.momo.savanger.api.debt.Debt;
import com.momo.savanger.api.debt.DebtDto;
import com.momo.savanger.api.debt.DebtMapper;
import com.momo.savanger.api.debt.DebtQuery;
import com.momo.savanger.api.debt.DebtService;
import com.momo.savanger.api.debt.PayDebtDto;
import com.momo.savanger.api.debt.constraints.CanAccessDebt;
import com.momo.savanger.api.user.User;
import com.momo.savanger.constants.Endpoints;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@PreAuthorize("isFullyAuthenticated()")
public class DebtController {

    private final DebtService debtService;

    private final DebtMapper debtMapper;

    private final BudgetPermissionService budgetPermissionService;

    @PostMapping(Endpoints.DEBTS)
    public DebtDto create(
            @Valid @RequestBody CreateDebtDto createDebtDto,
            @AuthenticationPrincipal User user) {

        return this.toSanitizedDebtDto(this.debtService.create(createDebtDto), user);
    }

    @GetMapping(Endpoints.DEBT)
    public DebtDto getDebt(
            @PathVariable("id") @CanAccessDebt Long debtId,
            @AuthenticationPrincipal User user) {

        return this.toSanitizedDebtDto(this.debtService.findAndFetchDetails(debtId), user);
    }

    @PostMapping(Endpoints.DEBTS_SEARCH)
    public PagedModel<DebtDto> searchDebts(
            @Valid @RequestBody DebtQuery query,
            @AuthenticationPrincipal User user) {

        return new PagedModel<>(
                this.debtService
                        .search(query)
                        .map(debt -> this.toSanitizedDebtDto(debt, user))
        );
    }

    @PostMapping(Endpoints.PAY_DEBT)
    public DebtDto pay(
            @PathVariable Long id,
            @Valid @RequestBody PayDebtDto dto,
            @AuthenticationPrincipal User user) {

        return this.toSanitizedDebtDto(this.debtService.pay(id, dto), user);
    }

    private DebtDto toSanitizedDebtDto(Debt debt, User user) {
        final DebtDto dto = this.debtMapper.toDebtDto(debt);

        final boolean canAccessReceiver = this.budgetPermissionService.isMember(
                user.getId(),
                debt.getReceiverBudgetId(),
                false
        );
        final boolean canAccessLender = this.budgetPermissionService.isMember(
                user.getId(),
                debt.getLenderBudgetId(),
                false
        );

        if (!canAccessReceiver && dto.getReceiverBudget() != null) {
            dto.setReceiverBudget(BudgetSimpleDto.sanitized(
                    dto.getReceiverBudget().getId(),
                    dto.getReceiverBudget().getBudgetName()
            ));
        }
        if (!canAccessLender && dto.getLenderBudget() != null) {
            dto.setLenderBudget(BudgetSimpleDto.sanitized(
                    dto.getLenderBudget().getId(),
                    dto.getLenderBudget().getBudgetName()
            ));
        }

        final boolean canPay = this.budgetPermissionService.hasPermission(
                user,
                debt.getReceiverBudgetId(),
                BudgetPermission.PAY_DEBTS,
                true
        ) && this.budgetPermissionService.hasPermission(
                user,
                debt.getLenderBudgetId(),
                BudgetPermission.PAY_DEBTS,
                true
        );
        dto.setCanPay(canPay);

        return dto;
    }

}
