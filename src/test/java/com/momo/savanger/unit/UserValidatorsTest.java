package com.momo.savanger.unit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.UserService;
import com.momo.savanger.api.user.constraints.ValidRegisterUserValidator;
import com.momo.savanger.api.user.constraints.ValidUpdatePasswordValidator;
import com.momo.savanger.api.user.constraints.ValidUpdateUserValidator;
import com.momo.savanger.api.user.dto.RegisterUserDto;
import com.momo.savanger.api.user.dto.UpdatePasswordDto;
import com.momo.savanger.api.user.dto.UpdateUserDto;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
public class UserValidatorsTest {

    @Mock
    private UserService userService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ConstraintValidatorContext context;

    @Mock
    private ConstraintViolationBuilder violationBuilder;

    @Mock
    private NodeBuilderCustomizableContext nodeBuilder;

    private ValidRegisterUserValidator registerValidator;
    private ValidUpdateUserValidator updateUserValidator;
    private ValidUpdatePasswordValidator updatePasswordValidator;

    @BeforeEach
    void setUp() {
        lenient().when(this.context.buildConstraintViolationWithTemplate(anyString()))
                .thenReturn(this.violationBuilder);
        lenient().when(this.violationBuilder.addPropertyNode(anyString()))
                .thenReturn(this.nodeBuilder);
        lenient().when(this.nodeBuilder.addConstraintViolation())
                .thenReturn(this.context);

        this.registerValidator = new ValidRegisterUserValidator(this.userService);
        this.updateUserValidator = new ValidUpdateUserValidator(this.userService);
        this.updatePasswordValidator = new ValidUpdatePasswordValidator(this.passwordEncoder);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void mockLoggedInUser(Long id, String username, String encodedPassword) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setPassword(encodedPassword);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of())
        );
    }

    @Test
    public void testRegisterValidator_validPayload_returnsTrue() {
        RegisterUserDto dto = new RegisterUserDto();
        dto.setUsername("freshuser");
        dto.setPassword("pass123");
        dto.setConfirmPassword("pass123");

        when(this.userService.existsByUsername("freshuser")).thenReturn(false);

        assertTrue(this.registerValidator.isValid(dto, this.context));
    }

    @Test
    public void testRegisterValidator_duplicateUsername_returnsFalse() {
        RegisterUserDto dto = new RegisterUserDto();
        dto.setUsername("taken");
        dto.setPassword("pass123");
        dto.setConfirmPassword("pass123");

        when(this.userService.existsByUsername("taken")).thenReturn(true);

        assertFalse(this.registerValidator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("username");
    }

    @Test
    public void testRegisterValidator_mismatchedPasswords_returnsFalse() {
        RegisterUserDto dto = new RegisterUserDto();
        dto.setUsername("freshuser");
        dto.setPassword("pass123");
        dto.setConfirmPassword("different");

        when(this.userService.existsByUsername("freshuser")).thenReturn(false);

        assertFalse(this.registerValidator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("confirmPassword");
    }

    @Test
    public void testUpdateUserValidator_duplicateUsernameOfOtherUser_returnsFalse() {
        this.mockLoggedInUser(1L, "Ignat", "hash");

        UpdateUserDto dto = new UpdateUserDto();
        dto.setUsername("Roza");

        when(this.userService.existsByUsernameExcludingId("Roza", 1L)).thenReturn(true);

        assertFalse(this.updateUserValidator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("username");
    }

    @Test
    public void testUpdateUserValidator_ownOrUniqueUsername_returnsTrue() {
        this.mockLoggedInUser(1L, "Ignat", "hash");

        UpdateUserDto dto = new UpdateUserDto();
        dto.setUsername("Ignat");

        when(this.userService.existsByUsernameExcludingId("Ignat", 1L)).thenReturn(false);

        assertTrue(this.updateUserValidator.isValid(dto, this.context));
    }

    @Test
    public void testUpdatePasswordValidator_valid_returnsTrue() {
        this.mockLoggedInUser(1L, "Ignat", "encoded-old");

        UpdatePasswordDto dto = new UpdatePasswordDto();
        dto.setCurrentPassword("old123");
        dto.setNewPassword("new123");
        dto.setConfirmPassword("new123");

        when(this.passwordEncoder.matches("old123", "encoded-old")).thenReturn(true);

        assertTrue(this.updatePasswordValidator.isValid(dto, this.context));
    }

    @Test
    public void testUpdatePasswordValidator_wrongCurrentPassword_returnsFalse() {
        this.mockLoggedInUser(1L, "Ignat", "encoded-old");

        UpdatePasswordDto dto = new UpdatePasswordDto();
        dto.setCurrentPassword("wrong");
        dto.setNewPassword("new123");
        dto.setConfirmPassword("new123");

        when(this.passwordEncoder.matches("wrong", "encoded-old")).thenReturn(false);

        assertFalse(this.updatePasswordValidator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("currentPassword");
    }

    @Test
    public void testUpdatePasswordValidator_mismatchedConfirmPassword_returnsFalse() {
        this.mockLoggedInUser(1L, "Ignat", "encoded-old");

        UpdatePasswordDto dto = new UpdatePasswordDto();
        dto.setCurrentPassword("old123");
        dto.setNewPassword("new123");
        dto.setConfirmPassword("other123");

        when(this.passwordEncoder.matches("old123", "encoded-old")).thenReturn(true);

        assertFalse(this.updatePasswordValidator.isValid(dto, this.context));
        verify(this.violationBuilder).addPropertyNode("confirmPassword");
    }
}
