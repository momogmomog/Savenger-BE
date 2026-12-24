package com.momo.savanger.integration.web;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.momo.savanger.api.authtoken.AuthToken;
import com.momo.savanger.api.authtoken.AuthTokenService;
import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.UserRepository;
import com.momo.savanger.api.user.dto.RegisterUserDto;
import com.momo.savanger.constants.Endpoints;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Sql("classpath:/sql/user-it-data.sql")
@Sql(statements = "ALTER TABLE users ALTER COLUMN id RESTART WITH 100")
@Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
public class SecurityControllerIt extends BaseControllerIt {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthTokenService authTokenService;

    @Test
    public void testRegister_validPayload_shouldCreateUser() throws Exception {
        RegisterUserDto dto = new RegisterUserDto();
        dto.setUsername("newbie");
        dto.setPassword("pass123");
        dto.setConfirmPassword("pass123");

        super.postOK(Endpoints.REGISTER, dto,
                jsonPath("$.username", is("newbie"))
        );

        User created = this.userRepository.findByUsername("newbie").orElse(null);
        assertNotNull(created);
        assertTrue(this.passwordEncoder.matches("pass123", created.getPassword()));
    }

    @Test
    public void testRegister_duplicateUsername_shouldReturnBadRequest() throws Exception {
        RegisterUserDto dto = new RegisterUserDto();
        dto.setUsername("Ignat");
        dto.setPassword("pass123");
        dto.setConfirmPassword("pass123");

        super.post(Endpoints.REGISTER, dto, HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.[?(@.field == \"username\")]").exists()
        );
    }

    @Test
    public void testRegister_mismatchedPasswords_shouldReturnBadRequest() throws Exception {
        RegisterUserDto dto = new RegisterUserDto();
        dto.setUsername("uniqueUser");
        dto.setPassword("pass123");
        dto.setConfirmPassword("different");

        super.post(Endpoints.REGISTER, dto, HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.[?(@.field == \"confirmPassword\")]").exists()
        );
    }

    @Test
    public void testLogout_withValidToken_shouldRemoveCurrentTokenOnly() throws Exception {
        User user = this.userRepository.findById(1L).orElseThrow();
        AuthToken token1 = this.authTokenService.createToken(user);
        AuthToken token2 = this.authTokenService.createToken(user);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", token1.getId());

        super.post(Endpoints.LOGOUT, null, HttpStatus.OK, headers);

        assertNull(this.authTokenService.findById(token1.getId()));
        assertNotNull(this.authTokenService.findById(token2.getId()));
    }

    @Test
    public void testLogoutAll_withValidToken_shouldRemoveAllUserTokens() throws Exception {
        User user = this.userRepository.findById(1L).orElseThrow();
        AuthToken token1 = this.authTokenService.createToken(user);
        AuthToken token2 = this.authTokenService.createToken(user);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", token1.getId());

        super.post(Endpoints.LOGOUT_ALL, null, HttpStatus.OK, headers);

        assertNull(this.authTokenService.findById(token1.getId()));
        assertNull(this.authTokenService.findById(token2.getId()));
    }

    @Test
    public void testLogout_unauthenticated_shouldReturnUnauthorized() throws Exception {
        super.post(Endpoints.LOGOUT, null, HttpStatus.UNAUTHORIZED);
    }
}
