package com.momo.savanger.api.user.constraints;

import com.momo.savanger.api.user.UserService;
import com.momo.savanger.api.user.dto.RegisterUserDto;
import com.momo.savanger.api.util.ValidationUtil;
import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ValidRegisterUserValidator implements
        ConstraintValidator<ValidRegisterUser, RegisterUserDto> {

    private final UserService userService;

    @Override
    public boolean isValid(RegisterUserDto dto, ConstraintValidatorContext context) {
        if (dto == null) {
            return true;
        }

        boolean valid = true;

        if (dto.getUsername() != null && !dto.getUsername().isBlank()) {
            final String trimmed = dto.getUsername().trim();
            if (this.userService.existsByUsername(trimmed)) {
                ValidationUtil.fail(context, "username", ValidationMessages.USERNAME_ALREADY_TAKEN);
                valid = false;
            }
        }

        if (dto.getPassword() != null && dto.getConfirmPassword() != null
                && !Objects.equals(dto.getPassword(), dto.getConfirmPassword())) {
            ValidationUtil.fail(
                    context,
                    "confirmPassword",
                    ValidationMessages.PASSWORDS_DO_NOT_MATCH
            );
            valid = false;
        }

        return valid;
    }
}
