package com.bankcards.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@DisplayName("Security Integration Tests")
class SecurityIT {
    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    @DisplayName("Should return 401 when accessing protected endpoint without token")
    void testUnauthorizedAccess() throws Exception {
        mockMvc.perform(get("/api/cards/my"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 403 when USER tries to access ADMIN endpoint")
    @WithMockUser(roles = {"USER"})
    void testUserAccessingAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should allow ADMIN to access admin endpoints")
    @WithMockUser(roles = {"ADMIN"})
    void testAdminAccessingAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should allow public access to auth endpoints")
    void testPublicAuthEndpoints() throws Exception {
        String registerJson = """
                {
                    "username": "testuser",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Should allow public access to Swagger UI")
    void testSwaggerAccess() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("Should protect transfer endpoints - require authentication")
    void testTransferEndpointProtection() throws Exception {
        String transferJson = """
                {
                    "fromCardId": 1,
                    "toCardId": 2,
                    "amount": 100.00
                }
                """;

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should forbid USER from creating cards")
    @WithMockUser(roles = {"USER"})
    void testUserCannotCreateCards() throws Exception {
        String cardJson = """
                {
                    "userId": 1,
                    "ownerName": "Test User",
                    "expirationDate": "2027-12-31"
                }
                """;

        mockMvc.perform(post("/api/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cardJson))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should forbid USER from deleting users")
    @WithMockUser(roles = {"USER"})
    void testUserCannotDeleteUsers() throws Exception {
        mockMvc.perform(delete("/api/users/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should allow ADMIN to create users")
    @WithMockUser(roles = {"ADMIN"})
    void testAdminCanCreateUsers() throws Exception {
        String userJson = """
                {
                    "username": "newuser",
                    "password": "password123",
                    "role": "USER"
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson))
                .andExpect(status().isOk());
    }
}
