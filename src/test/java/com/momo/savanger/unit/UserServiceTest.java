package com.momo.savanger.unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.UserRepository;
import com.momo.savanger.api.user.UserServiceImpl;
import com.momo.savanger.api.user.dto.RegisterUserDto;
import com.momo.savanger.api.user.dto.UpdatePasswordDto;
import com.momo.savanger.api.user.dto.UpdateUserDto;
import com.momo.savanger.error.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    public void testRegister_trimsUsernameEncodesPasswordAndSetsDate() {
        RegisterUserDto dto = new RegisterUserDto();
        dto.setUsername("  newuser  ");
        dto.setPassword("secret123");
        dto.setConfirmPassword("secret123");

        when(this.passwordEncoder.encode("secret123")).thenReturn("encoded-secret");
        when(this.userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        User created = this.userService.register(dto);

        assertEquals("newuser", created.getUsername());
        assertEquals("encoded-secret", created.getPassword());
        assertNotNull(created.getDateRegistered());
        verify(this.userRepository).saveAndFlush(created);
    }

    @Test
    public void testUpdate_trimsAndUpdatesUsername() {
        User existing = new User();
        existing.setId(1L);
        existing.setUsername("oldName");

        UpdateUserDto dto = new UpdateUserDto();
        dto.setUsername("  newName  ");

        when(this.userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(this.userRepository.saveAndFlush(existing)).thenReturn(existing);

        User updated = this.userService.update(1L, dto);

        assertEquals("newName", updated.getUsername());
        verify(this.userRepository).saveAndFlush(existing);
    }

    @Test
    public void testUpdatePassword_encodesAndSavesNewPassword() {
        User existing = new User();
        existing.setId(1L);
        existing.setPassword("old-hash");

        UpdatePasswordDto dto = new UpdatePasswordDto();
        dto.setCurrentPassword("old");
        dto.setNewPassword("newPass");
        dto.setConfirmPassword("newPass");

        when(this.userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(this.passwordEncoder.encode("newPass")).thenReturn("new-hash");
        when(this.userRepository.saveAndFlush(existing)).thenReturn(existing);

        this.userService.updatePassword(1L, dto);

        assertEquals("new-hash", existing.getPassword());
        verify(this.userRepository).saveAndFlush(existing);
    }

    @Test
    public void testUpdate_missingUser_throwsApiException() {
        UpdateUserDto dto = new UpdateUserDto();
        dto.setUsername("someone");

        when(this.userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> this.userService.update(999L, dto));
    }

    @Test
    public void testExistsByUsernameMethods_delegateToRepository() {
        when(this.userRepository.existsByUsernameIgnoreCase("alice")).thenReturn(true);
        when(this.userRepository.existsByUsernameIgnoreCaseAndIdNot("alice", 1L)).thenReturn(true);

        assertTrue(this.userService.existsByUsername("alice"));
        assertTrue(this.userService.existsByUsernameExcludingId("alice", 1L));
    }
}
