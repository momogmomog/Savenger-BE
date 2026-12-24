package com.momo.savanger.integration.web;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.momo.savanger.api.user.User;
import com.momo.savanger.api.user.UserRepository;
import com.momo.savanger.api.user.dto.UpdatePasswordDto;
import com.momo.savanger.api.user.dto.UpdateUserDto;
import com.momo.savanger.constants.Endpoints;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.Sql.ExecutionPhase;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Sql("classpath:/sql/user-it-data.sql")
@Sql(value = "classpath:/sql/del-user-it-data.sql", executionPhase = ExecutionPhase.AFTER_TEST_METHOD)
public class UserControllerIt extends BaseControllerIt {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetDetails() throws Exception {

        User user = this.userRepository.findById(1L).orElse(null);
        System.out.println(user.getDateRegistered());

        super.getOK(Endpoints.USER_DETAILS,
                jsonPath("$.id", is(1)),
                jsonPath("$.username", is("Ignat"))
        );
    }

    @Test
    public void testGetDetails_withoutMockedUser() throws Exception {

        super.get(Endpoints.USER_DETAILS, HttpStatus.UNAUTHORIZED);
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetOtherUser() throws Exception {

        super.getOK("/user-details/Coco",
                jsonPath("$.id", is(3)),
                jsonPath("$.username", is("Coco"))
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testGetOtherUser_invalidUsername() throws Exception {

        super.get("/user-details/momo", HttpStatus.NOT_FOUND);
    }

    @Test
    public void testGetOtherUser_withNoMockedUser() throws Exception {

        super.get("/user-details/Coco", HttpStatus.UNAUTHORIZED);
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testUpdateUser_validUsername_shouldUpdate() throws Exception {
        UpdateUserDto dto = new UpdateUserDto();
        dto.setUsername("IgnatUpdated");

        super.putOK(Endpoints.USER_DETAILS, dto,
                jsonPath("$.id", is(1)),
                jsonPath("$.username", is("IgnatUpdated"))
        );

        User updated = this.userRepository.findById(1L).orElseThrow();
        assertEquals("IgnatUpdated", updated.getUsername());
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testUpdateUser_duplicateUsername_shouldReturnBadRequest() throws Exception {
        UpdateUserDto dto = new UpdateUserDto();
        dto.setUsername("Roza");

        super.put(Endpoints.USER_DETAILS, dto, HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.[?(@.field == \"username\")]").exists()
        );
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testUpdatePassword_valid_shouldUpdateHash() throws Exception {
        User user = this.userRepository.findById(1L).orElseThrow();
        user.setPassword(this.passwordEncoder.encode("current123"));
        this.userRepository.saveAndFlush(user);

        // Update password directly on logged-in security principal too
        UpdatePasswordDto dto = new UpdatePasswordDto();
        dto.setCurrentPassword("current123");
        dto.setNewPassword("newpass456");
        dto.setConfirmPassword("newpass456");

        // Re-authenticate principal with updated password hash
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(
                        new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                                user, null, user.getAuthorities()
                        )
                );

        super.putOK(Endpoints.USER_PASSWORD, dto);

        User reloaded = this.userRepository.findById(1L).orElseThrow();
        assertTrue(this.passwordEncoder.matches("newpass456", reloaded.getPassword()));
    }

    @Test
    @WithLocalMockedUser(username = Constants.FIRST_USER_USERNAME)
    public void testUpdatePassword_wrongCurrentPassword_shouldReturnBadRequest() throws Exception {
        UpdatePasswordDto dto = new UpdatePasswordDto();
        dto.setCurrentPassword("totally-wrong");
        dto.setNewPassword("newpass456");
        dto.setConfirmPassword("newpass456");

        super.put(Endpoints.USER_PASSWORD, dto, HttpStatus.BAD_REQUEST,
                jsonPath("fieldErrors.[?(@.field == \"currentPassword\")]").exists()
        );
    }

    @Test
    public void testUpdateUser_unauthenticated_shouldReturnUnauthorized() throws Exception {
        UpdateUserDto dto = new UpdateUserDto();
        dto.setUsername("Anon");

        super.put(Endpoints.USER_DETAILS, dto, HttpStatus.UNAUTHORIZED);
    }
}
