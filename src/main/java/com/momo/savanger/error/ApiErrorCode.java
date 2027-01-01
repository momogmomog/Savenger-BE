package com.momo.savanger.error;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.springframework.http.HttpStatus;

@ToString
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public enum ApiErrorCode {
    ERR_0001(HttpStatus.INTERNAL_SERVER_ERROR, "There was an error"),
    ERR_0002(HttpStatus.BAD_REQUEST, "Payload contains constraint violations"),
    ERR_0003(HttpStatus.UNAUTHORIZED, "Invalid Credentials"),
    ERR_0004(HttpStatus.NOT_FOUND, "Budget not found"),
    ERR_0005(HttpStatus.NOT_FOUND, "Category not found"),
    ERR_0006(HttpStatus.NOT_FOUND, "Tag not found"),
    ERR_0007(HttpStatus.UNAUTHORIZED, "Unauthorized"),
    ERR_0008(HttpStatus.UNAUTHORIZED, "User is not logged in"),
    ERR_0009(HttpStatus.NOT_FOUND, "User not found"),
    ERR_0010(HttpStatus.NOT_FOUND, "Transaction not found"),
    ERR_0011(HttpStatus.BAD_REQUEST, "Error during request processing"),
    ERR_0012(HttpStatus.NOT_FOUND, "Revision not found"),
    ERR_0013(HttpStatus.NOT_FOUND, "Debt not found"),
    ERR_0014(HttpStatus.BAD_REQUEST, "Budget does not have enough money"),
    ERR_0015(HttpStatus.NOT_FOUND, "Prepayment not found"),
    ERR_0016(HttpStatus.NOT_FOUND, "Recurring transaction not found"),
    ERR_0017(HttpStatus.BAD_REQUEST, "Recurring rule is not valid"),
    ERR_0018(HttpStatus.NOT_FOUND, "Transfer not found"),
    ERR_0019(HttpStatus.NOT_FOUND, "TransferTransaction not found"),
    ERR_0020(HttpStatus.BAD_REQUEST, "Error fetching transfer transaction data"),
    ERR_0021(HttpStatus.BAD_REQUEST, "Cannot revert transfer transaction"),
    ERR_0022(HttpStatus.BAD_REQUEST, "Cannot generate initial date from RRule"),
    ERR_0023(HttpStatus.PRECONDITION_FAILED,
            "Cannot proceed prepayment due to completed recurring transaction"),
    ERR_0024(HttpStatus.BAD_REQUEST, "Budget field is not updatable!"),
    ERR_0025(HttpStatus.FORBIDDEN, "Access denied"),
    ERR_0026(HttpStatus.BAD_REQUEST, "System or revised transactions cannot be modified or deleted"),
    ERR_0027(HttpStatus.BAD_REQUEST, "Invalid permission configuration"),
    ERR_0028(HttpStatus.BAD_REQUEST, "Budget is inactive"),
    ERR_0029(HttpStatus.BAD_REQUEST, "Resulting real balance cannot be negative"),
    ;

    public final HttpStatus status;
    public final String message;

}
