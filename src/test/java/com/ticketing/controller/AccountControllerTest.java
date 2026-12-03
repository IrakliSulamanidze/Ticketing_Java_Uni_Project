package com.ticketing.controller;

import com.ticketing.config.SecurityConfig;
import com.ticketing.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// goes through the real controller and error handler, only the service is fake
@WebMvcTest(AccountController.class)
@Import(SecurityConfig.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Test
    void wrongEmailIsNamedInTheError() throws Exception {
        // arrange
        String json = "{\"name\": \"Anna\", \"email\": \"not-an-email\", \"password\": \"secret123\"}";

        // act + assert
        mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("email must be a well-formed email address"))
                .andExpect(jsonPath("$.path").value("/api/register"));
    }

    @Test
    void notLoggedInGives401() throws Exception {
        // act + assert
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }
}
