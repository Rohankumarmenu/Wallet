/*
package com.rs.payments.wallet.controller;

import java.util.UUID;
import com.rs.payments.wallet.BaseIntegrationTest;
import com.rs.payments.wallet.dto.CreateWalletRequest;
import com.rs.payments.wallet.model.User;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

class WalletIntegrationTest extends BaseIntegrationTest {

    private final RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldCreateWalletForExistingUser() {
        User user = new User();
        user.setUsername("walletuser");
        user.setEmail("wallet@example.com");
        user = userRepository.save(user);

        CreateWalletRequest request = new CreateWalletRequest();
        request.setUserId(user.getId());

        String url = "http://localhost:" + port + "/wallets";
        ResponseEntity<Wallet> response = restTemplate.postForEntity(url, request, Wallet.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isNotNull();
        assertThat(response.getBody().getUser().getId()).isEqualTo(user.getId());
    }

    @Test
    void shouldReturnNotFoundForNonExistentUser() {
        CreateWalletRequest request = new CreateWalletRequest();
        request.setUserId(UUID.randomUUID());

        String url = "http://localhost:" + port + "/wallets";
        try {
            restTemplate.postForEntity(url, request, String.class);
        } catch (org.springframework.web.client.HttpClientErrorException e) {
            assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        }
    }
}
*/

package com.rs.payments.wallet.controller;

import com.rs.payments.wallet.BaseIntegrationTest;
import com.rs.payments.wallet.dto.AmountRequest;
import com.rs.payments.wallet.dto.CreateWalletRequest;
import com.rs.payments.wallet.model.User;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletIntegrationTest extends BaseIntegrationTest {

    private final RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private UserRepository userRepository;

    private User user;
    private String baseUrl;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUsername("testuser_" + System.currentTimeMillis());
        user.setEmail("test_" + System.currentTimeMillis() + "@example.com");
        user = userRepository.save(user);
        baseUrl = "http://localhost:" + port + "/wallets";
    }

    @Test
    @DisplayName("Should create wallet and return 201")
    void shouldCreateWallet() {
        CreateWalletRequest request = new CreateWalletRequest();
        request.setUserId(user.getId());

        ResponseEntity<Wallet> response = restTemplate.postForEntity(baseUrl, request, Wallet.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should return 404 for non-existent user")
    void shouldReturn404ForNonExistentUser() {
        CreateWalletRequest request = new CreateWalletRequest();
        request.setUserId(java.util.UUID.randomUUID());

        assertThatThrownBy(() -> restTemplate.postForEntity(baseUrl, request, String.class))
                .isInstanceOf(HttpClientErrorException.NotFound.class);
    }

    @Test
    @DisplayName("Should deposit funds successfully")
    void shouldDepositFunds() {
        Wallet wallet = createWalletForUser();

        AmountRequest request = new AmountRequest();
        request.setAmount(BigDecimal.valueOf(100));

        ResponseEntity<Wallet> response = restTemplate.postForEntity(
                baseUrl + "/" + wallet.getId() + "/deposit", request, Wallet.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getBalance()).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    @DisplayName("Should withdraw funds successfully")
    void shouldWithdrawFunds() {
        Wallet wallet = createWalletForUser();
        deposit(wallet, BigDecimal.valueOf(200));

        AmountRequest request = new AmountRequest();
        request.setAmount(BigDecimal.valueOf(50));

        ResponseEntity<Wallet> response = restTemplate.postForEntity(
                baseUrl + "/" + wallet.getId() + "/withdraw", request, Wallet.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getBalance()).isEqualByComparingTo(BigDecimal.valueOf(150));
    }

    @Test
    @DisplayName("Should return 400 on insufficient funds")
    void shouldReturn400OnInsufficientFunds() {
        Wallet wallet = createWalletForUser();

        AmountRequest request = new AmountRequest();
        request.setAmount(BigDecimal.valueOf(999));

        assertThatThrownBy(() -> restTemplate.postForEntity(
                baseUrl + "/" + wallet.getId() + "/withdraw", request, String.class))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
    }

    @Test
    @DisplayName("Should return balance")
    void shouldReturnBalance() {
        Wallet wallet = createWalletForUser();
        deposit(wallet, BigDecimal.valueOf(75));

        ResponseEntity<Map> response = restTemplate.getForEntity(
                baseUrl + "/" + wallet.getId() + "/balance", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKey("balance");
    }

    // ── helpers ──────────────────────────────────────────────────────────

    private Wallet createWalletForUser() {
        CreateWalletRequest request = new CreateWalletRequest();
        request.setUserId(user.getId());
        return restTemplate.postForEntity(baseUrl, request, Wallet.class).getBody();
    }

    private void deposit(Wallet wallet, BigDecimal amount) {
        AmountRequest request = new AmountRequest();
        request.setAmount(amount);
        restTemplate.postForEntity(baseUrl + "/" + wallet.getId() + "/deposit",
                request, Wallet.class);
    }
}
