package com.momo.savanger.api.user.dto;

import com.momo.savanger.api.user.constraints.ValidUpdateUser;
import com.momo.savanger.constants.Lengths;
import com.momo.savanger.constants.ValidationMessages;
import com.momo.savanger.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

@Data
@ValidUpdateUser
public class UpdateUserDto {

    @NotNull
    @Length(min = 3, max = Lengths.MAX_NAME, message = ValidationMessages.TEXT_MUST_BE_BETWEEN)
    private String username;
}
