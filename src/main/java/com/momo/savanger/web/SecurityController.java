package com.momo.savanger.web;

import com.momo.savanger.api.authtoken.AuthToken;
import com.momo.savanger.api.authtoken.AuthTokenService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.UserDto;
import com.momo.savanger.api.user.UserMapper;
import com.momo.savanger.api.user.UserService;
import com.momo.savanger.api.user.dto.RegisterUserDto;
import com.momo.savanger.constants.Endpoints;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SecurityController {

    private final UserService userService;

    private final UserMapper userMapper;

    private final AuthTokenService authTokenService;

    @Value("${header.authtoken.name}")
    private final String authTokenName;

    @Value("${authtoken.max.inactivity.minutes}")
    private final int maxInactiveMin;

    @PostMapping(Endpoints.LOGIN)
    @PreAuthorize("isFullyAuthenticated()")
    public LoginSuccessDto authorizeAction(HttpSession session) {
        return new LoginSuccessDto(
                session.getAttribute(this.authTokenName) + "",
                this.maxInactiveMin
        );
    }

    @PostMapping(Endpoints.REGISTER)
    public UserDto register(@Valid @RequestBody RegisterUserDto registerUserDto) {
        return this.userMapper.toUserDto(this.userService.register(registerUserDto));
    }

    @PostMapping(Endpoints.LOGOUT)
    @PreAuthorize("isFullyAuthenticated()")
    public void logout(HttpServletRequest request) {
        final String tokenId = request.getHeader(this.authTokenName);
        if (tokenId != null) {
            final AuthToken token = this.authTokenService.findById(tokenId);
            if (token != null) {
                this.authTokenService.remove(token);
            }
        }
    }

    @PostMapping(Endpoints.LOGOUT_ALL)
    @PreAuthorize("isFullyAuthenticated()")
    public void logoutAll(@AuthenticationPrincipal User user) {
        this.authTokenService.findByUser(user).forEach(this.authTokenService::remove);
    }

    public record LoginSuccessDto(String authToken, int maxInactiveMinutes) {

    }
}
