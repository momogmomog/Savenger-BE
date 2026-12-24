package com.momo.savanger.api.user;

import com.momo.savanger.api.user.dto.RegisterUserDto;
import com.momo.savanger.api.user.dto.UpdatePasswordDto;
import com.momo.savanger.api.user.dto.UpdateUserDto;
import com.momo.savanger.error.ApiErrorCode;
import com.momo.savanger.error.ApiException;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return this.userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        String.format("%s does not exist!", username)
                ));
    }

    @Override
    public Optional<User> findById(Long id) {
        return this.userRepository.findById(id);
    }

    @Override
    public User getById(Long id) {
        return this.userRepository.findById(id)
                .orElseThrow(() -> ApiException.with(ApiErrorCode.ERR_0009));
    }

    @Override
    public User getByUsername(String username) {
        return this.userRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.with(ApiErrorCode.ERR_0009));
    }

    @Override
    @Transactional
    public User register(RegisterUserDto dto) {
        final User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setPassword(this.passwordEncoder.encode(dto.getPassword()));
        user.setDateRegistered(LocalDateTime.now());

        return this.userRepository.saveAndFlush(user);
    }

    @Override
    @Transactional
    public User update(Long userId, UpdateUserDto dto) {
        final User user = this.getById(userId);
        user.setUsername(dto.getUsername().trim());

        return this.userRepository.saveAndFlush(user);
    }

    @Override
    @Transactional
    public void updatePassword(Long userId, UpdatePasswordDto dto) {
        final User user = this.getById(userId);
        user.setPassword(this.passwordEncoder.encode(dto.getNewPassword()));

        this.userRepository.saveAndFlush(user);
    }

    @Override
    public boolean existsByUsername(String username) {
        return this.userRepository.existsByUsernameIgnoreCase(username);
    }

    @Override
    public boolean existsByUsernameExcludingId(String username, Long id) {
        return this.userRepository.existsByUsernameIgnoreCaseAndIdNot(username, id);
    }
}
