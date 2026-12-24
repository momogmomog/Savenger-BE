package com.momo.savanger.api.user.dto;

import com.momo.savanger.api.user.constraints.ValidUpdatePassword;
import com.momo.savanger.constants.Lengths;
import com.momo.savanger.constants.ValidationMessages;
import com.momo.savanger.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

@Data
@ValidUpdatePassword
public class UpdatePasswordDto {

    @NotNull
    private String currentPassword;

    @NotNull
    @Length(min = 3, max = Lengths.MAX_VARCHAR, message = ValidationMessages.TEXT_MUST_BE_BETWEEN)
    private String newPassword;

    @NotNull
    private String confirmPassword;
}
