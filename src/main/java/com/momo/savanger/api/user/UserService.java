package com.momo.savanger.api.user;

import com.momo.savanger.api.user.dto.RegisterUserDto;
import com.momo.savanger.api.user.dto.UpdatePasswordDto;
import com.momo.savanger.api.user.dto.UpdateUserDto;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {

    Optional<User> findById(Long id);

    User getById(Long id);

    User getByUsername(String username);

    User register(RegisterUserDto dto);

    User update(Long userId, UpdateUserDto dto);

    void updatePassword(Long userId, UpdatePasswordDto dto);

    boolean existsByUsername(String username);

    boolean existsByUsernameExcludingId(String username, Long id);
}
