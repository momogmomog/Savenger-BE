package com.momo.savanger.web;

import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.transaction.TransactionMapper;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.transaction.constraints.CanViewTransaction;
import com.momo.savanger.api.transaction.dto.CreateTransactionDto;
import com.momo.savanger.api.transaction.dto.EditTransactionDto;
import com.momo.savanger.api.transaction.dto.TransactionDtoDetailed;
import com.momo.savanger.api.transaction.dto.TransactionSearchQuery;
import com.momo.savanger.api.transaction.dto.TransactionSearchResponseDto;
import com.momo.savanger.api.user.User;
import com.momo.savanger.constants.Endpoints;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.http.MediaType;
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
public class TransactionController {

    private final TransactionService transactionService;

    private final TransactionMapper transactionMapper;

    private final BudgetPermissionService budgetPermissionService;

    @PostMapping(value = Endpoints.TRANSACTIONS, produces = MediaType.APPLICATION_JSON_VALUE)
    public TransactionSearchResponseDto create(
            @Valid @RequestBody CreateTransactionDto transactionDto,
            @AuthenticationPrincipal User user) {

        this.budgetPermissionService.requireCanCreateTransaction(
                user,
                transactionDto.getBudgetId(),
                transactionDto.getType(),
                transactionDto.getCategoryId()
        );

        return this.transactionMapper.toTransactionDto(
                this.transactionService.create(
                        this.transactionMapper.toCreateServiceDto(transactionDto),
                        user.getId()
                )
        );
    }

    @PostMapping(Endpoints.TRANSACTIONS_SEARCH)
    public PagedModel<TransactionSearchResponseDto> searchTransactions(
            @Valid @RequestBody TransactionSearchQuery query,
            @AuthenticationPrincipal User user) {
        return new PagedModel<>(this.transactionService
                .searchTransactions(query, user)
                .map(this.transactionMapper::toTransactionDto)
        );
    }

    @PutMapping(Endpoints.TRANSACTION)
    public TransactionDtoDetailed edit(@PathVariable Long id,
            @Valid @RequestBody EditTransactionDto dto) {

        return this.transactionMapper.toTransactionDtoDetailed(
                this.transactionService.edit(id, dto)
        );
    }

    @DeleteMapping(Endpoints.TRANSACTION)
    public void delete(@PathVariable Long id) {
        this.transactionService.deleteById(id);
    }

    @GetMapping(Endpoints.TRANSACTION)
    public TransactionDtoDetailed getTransaction(@PathVariable @CanViewTransaction Long id) {
        return this.transactionMapper.toTransactionDtoDetailed(
                this.transactionService.findAndFetchDetails(id)
        );
    }
}
