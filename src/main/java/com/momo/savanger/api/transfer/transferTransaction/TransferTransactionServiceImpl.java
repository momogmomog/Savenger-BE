package com.momo.savanger.api.transfer.transferTransaction;

import com.momo.savanger.api.budget.dto.BudgetSimpleDto;
import com.momo.savanger.api.budget.permission.BudgetPermission;
import com.momo.savanger.api.budget.permission.BudgetPermissionService;
import com.momo.savanger.api.transaction.TransactionService;
import com.momo.savanger.api.transaction.dto.TransactionDtoSimple;
import com.momo.savanger.api.transaction.dto.TransferTransactionPair;
import com.momo.savanger.api.transfer.Transfer;
import com.momo.savanger.api.transfer.TransferMapper;
import com.momo.savanger.api.transfer.TransferService;
import com.momo.savanger.api.transfer.dto.TransferFullDto;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.util.SecurityUtils;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TransferTransactionServiceImpl implements TransferTransactionService {

    private final TransferTransactionRepository transferTransactionRepository;

    private final TransactionService transactionService;

    private final TransferService transferService;

    private final TransferMapper transferMapper;

    private final BudgetPermissionService budgetPermissionService;

    @Override
    @Transactional
    public TransferTransactionDto create(CreateTransferTransactionDto dto) {
        final TransferTransaction transferTransaction = new TransferTransaction();
        transferTransaction.setTransferId(dto.getTransferId());

        this.transferTransactionRepository.saveAndFlush(transferTransaction);

        final Transfer transfer = this.transferService.getById(dto.getTransferId());

        this.transactionService.createTransferTransactions(
                dto,
                transferTransaction.getId(),
                transfer
        );

        return this.getTransferTransactionDto(transferTransaction.getId());
    }

    @Override
    public TransferTransactionDto getTransferTransactionDto(Long transferTransactionId) {

        final TransferTransaction transferTransaction = this.getTransferTransaction(
                transferTransactionId
        );

        final Transfer transfer = this.transferService.findAndFetchDetails(
                transferTransaction.getTransferId());

        final TransferFullDto transferFullDto = this.transferMapper.toTransferFullDto(transfer);

        final TransferTransactionPair transferTransactionPair = this.transactionService
                .getTransferTransactionPair(transferTransactionId);

        final User currentUser = SecurityUtils.getCurrentUser();
        final boolean canAccessSource = this.budgetPermissionService.isMember(
                currentUser.getId(),
                transfer.getSourceBudgetId(),
                false
        );
        final boolean canAccessReceiver = this.budgetPermissionService.isMember(
                currentUser.getId(),
                transfer.getReceiverBudgetId(),
                false
        );

        final TransactionDtoSimple sourceTx = transferTransactionPair.getSourceTransaction();
        final TransactionDtoSimple receiverTx = transferTransactionPair.getReceiverTransaction();

        if (!canAccessSource) {
            if (transferFullDto.getSourceBudget() != null) {
                transferFullDto.setSourceBudget(BudgetSimpleDto.sanitized(
                        transferFullDto.getSourceBudget().getId(),
                        transferFullDto.getSourceBudget().getBudgetName()
                ));
            }
            this.sanitizeTransactionForExternalViewer(sourceTx);
        }

        if (!canAccessReceiver) {
            if (transferFullDto.getReceiverBudget() != null) {
                transferFullDto.setReceiverBudget(BudgetSimpleDto.sanitized(
                        transferFullDto.getReceiverBudget().getId(),
                        transferFullDto.getReceiverBudget().getBudgetName()
                ));
            }
            this.sanitizeTransactionForExternalViewer(receiverTx);
        }

        final boolean canRevert = this.budgetPermissionService.hasPermission(
                currentUser,
                transfer.getSourceBudgetId(),
                BudgetPermission.MANAGE_TRANSFERS,
                true
        ) && this.budgetPermissionService.hasPermission(
                currentUser,
                transfer.getReceiverBudgetId(),
                BudgetPermission.MANAGE_TRANSFERS,
                true
        );

        final TransferTransactionDto transferTransactionDto = new TransferTransactionDto();

        transferTransactionDto.setTransfer(transferFullDto);
        transferTransactionDto.setTransferTransactionId(transferTransactionId);
        transferTransactionDto.setReceiverTransaction(receiverTx);
        transferTransactionDto.setSourceTransaction(sourceTx);
        transferTransactionDto.setCanRevert(canRevert);

        return transferTransactionDto;
    }

    @Override
    public TransferTransaction getTransferTransaction(Long transferTransactionId) {
        return this.transferTransactionRepository.findById(transferTransactionId)
                .orElseThrow(
                        () -> ApiException.with(ApiErrorCode.ERR_0019)
                );
    }

    @Override
    @Transactional
    public void revertTransferTransaction(Long transferTransactionId) {

        this.transactionService.deleteTransferTransactions(transferTransactionId);
        this.transferTransactionRepository.deleteById(transferTransactionId);
    }

    private void sanitizeTransactionForExternalViewer(TransactionDtoSimple tx) {
        if (tx == null) {
            return;
        }
        tx.setComment(null);
        tx.setCategoryId(null);
        tx.setUserId(null);
    }
}
