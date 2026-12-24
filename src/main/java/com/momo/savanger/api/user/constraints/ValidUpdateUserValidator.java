package com.momo.savanger.api.user.constraints;

import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.UserService;
import com.momo.savanger.api.user.dto.UpdateUserDto;
import com.momo.savanger.api.util.SecurityUtils;
import com.momo.savanger.api.util.ValidationUtil;
import com.momo.savanger.constants.ValidationMessages;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ValidUpdateUserValidator implements
        ConstraintValidator<ValidUpdateUser, UpdateUserDto> {

    private final UserService userService;

    @Override
    public boolean isValid(UpdateUserDto dto, ConstraintValidatorContext context) {
        if (dto == null || dto.getUsername() == null || dto.getUsername().isBlank()) {
            return true;
        }

        final User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return true;
        }

        final String trimmed = dto.getUsername().trim();
        if (this.userService.existsByUsernameExcludingId(trimmed, currentUser.getId())) {
            return ValidationUtil.fail(
                    context,
                    "username",
                    ValidationMessages.USERNAME_ALREADY_TAKEN
            );
        }

        return true;
    }
}
