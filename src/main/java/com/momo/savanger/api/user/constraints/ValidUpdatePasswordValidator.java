package com.momo.savanger.api.user.constraints;

import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.dto.UpdatePasswordDto;
import com.momo.savanger.api.util.SecurityUtils;
import com.momo.savanger.api.util.ValidationUtil;
import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ValidUpdatePasswordValidator implements
        ConstraintValidator<ValidUpdatePassword, UpdatePasswordDto> {

    private final PasswordEncoder passwordEncoder;

    @Override
    public boolean isValid(UpdatePasswordDto dto, ConstraintValidatorContext context) {
        if (dto == null) {
            return true;
        }

        boolean valid = true;
        final User currentUser = SecurityUtils.getCurrentUser();

        if (currentUser != null && dto.getCurrentPassword() != null
                && !this.passwordEncoder.matches(
                dto.getCurrentPassword(), currentUser.getPassword())) {
            ValidationUtil.fail(
                    context,
                    "currentPassword",
                    ValidationMessages.INCORRECT_CURRENT_PASSWORD
            );
            valid = false;
        }

        if (dto.getNewPassword() != null && dto.getConfirmPassword() != null
                && !Objects.equals(dto.getNewPassword(), dto.getConfirmPassword())) {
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
