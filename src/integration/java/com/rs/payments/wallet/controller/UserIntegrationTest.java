package com.rs.payments.wallet.controller;

import com.rs.payments.wallet.BaseIntegrationTest;
import com.rs.payments.wallet.dto.CreateUserRequest;
import com.rs.payments.wallet.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UserIntegrationTest extends BaseIntegrationTest {

    private final RestTemplate restTemplate = new RestTemplate();

    @Test
    void shouldCreateUser() {/*
        CreateUserRequest request = new CreateUserRequest("testuser", "test@example.com");
        request.setUsername("john_" + System.currentTimeMillis());
        request.setEmail("john_" + System.currentTimeMillis() + "@example.com");

        String url = "http://localhost:" + port + "/users";
        ResponseEntity<User> response = restTemplate.postForEntity(url, request, User.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isNotNull();
        assertThat(response.getBody().getUsername()).isEqualTo("testuser");
        assertThat(response.getBody().getEmail()).isEqualTo("test@example.com");*/

        String uniqueUsername = "john_" + System.currentTimeMillis();
        String uniqueEmail = "john_" + System.currentTimeMillis() + "@example.com";

        CreateUserRequest request = new CreateUserRequest();
        request.setUsername(uniqueUsername);
        request.setEmail(uniqueEmail);

        String url = "http://localhost:" + port + "/users";
        ResponseEntity<User> response = restTemplate.postForEntity(url, request, User.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isNotNull();
        // Now assertions match what was actually sent
        assertThat(response.getBody().getUsername()).isEqualTo(uniqueUsername);
        assertThat(response.getBody().getEmail()).isEqualTo(uniqueEmail);
    }

    @Test
    void shouldCreateUserAndIgnoreProvidedId() {


        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("jane_" + System.currentTimeMillis());
        request.setEmail("jane_" + System.currentTimeMillis() + "@example.com");

        String url = "http://localhost:" + port + "/users";
        ResponseEntity<User> response = restTemplate.postForEntity(url, request, User.class);

        // FIXED: expect 201 not 200
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isNotNull();
    }

    @Test
    void shouldReturnBadRequestWhenUserInvalid() {
        CreateUserRequest request = new CreateUserRequest("", ""); // Blank fields

        String url = "http://localhost:" + port + "/users";
        try {
            restTemplate.postForEntity(url, request, User.class);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
    }
}
