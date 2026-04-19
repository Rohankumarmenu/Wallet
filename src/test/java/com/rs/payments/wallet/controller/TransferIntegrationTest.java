package com.rs.payments.wallet.controller;

import com.rs.payments.wallet.BaseIntegrationTest;
import com.rs.payments.wallet.dto.AmountRequest;
import com.rs.payments.wallet.dto.CreateWalletRequest;
import com.rs.payments.wallet.dto.TransferRequest;
import com.rs.payments.wallet.dto.TransferResponse;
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

class TransferIntegrationTest extends BaseIntegrationTest {

    private final RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private UserRepository userRepository;

    private Wallet walletA;
    private Wallet walletB;
    private String transferUrl;

    @BeforeEach
    void setUp() {
        transferUrl = "http://localhost:" + port + "/transfers";
        walletA = createFundedWallet("userA_" + System.currentTimeMillis(), 500);
        walletB = createFundedWallet("userB_" + System.currentTimeMillis(), 100);
    }

    @Test
    @DisplayName("Should transfer funds between wallets")
    void shouldTransferFunds() {
        TransferRequest request = new TransferRequest();
        request.setFromWalletId(walletA.getId());
        request.setToWalletId(walletB.getId());
        request.setAmount(BigDecimal.valueOf(200));

        ResponseEntity<TransferResponse> response =
                restTemplate.postForEntity(transferUrl, request, TransferResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getAmount())
                .isEqualByComparingTo(BigDecimal.valueOf(200));

        // Verify balances updated
        BigDecimal balanceA = getBalance(walletA);
        BigDecimal balanceB = getBalance(walletB);
        assertThat(balanceA).isEqualByComparingTo(BigDecimal.valueOf(300));
        assertThat(balanceB).isEqualByComparingTo(BigDecimal.valueOf(300));
    }

    @Test
    @DisplayName("Should return 400 on insufficient funds — balances unchanged")
    void shouldReturn400OnInsufficientFunds() {
        TransferRequest request = new TransferRequest();
        request.setFromWalletId(walletA.getId());
        request.setToWalletId(walletB.getId());
        request.setAmount(BigDecimal.valueOf(9999));

        assertThatThrownBy(() ->
                restTemplate.postForEntity(transferUrl, request, String.class))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);

        // Balances must be unchanged — atomicity check
        assertThat(getBalance(walletA)).isEqualByComparingTo(BigDecimal.valueOf(500));
        assertThat(getBalance(walletB)).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    @DisplayName("Should return 404 when source wallet not found")
    void shouldReturn404WhenSourceWalletNotFound() {
        TransferRequest request = new TransferRequest();
        request.setFromWalletId(java.util.UUID.randomUUID());
        request.setToWalletId(walletB.getId());
        request.setAmount(BigDecimal.valueOf(50));

        assertThatThrownBy(() ->
                restTemplate.postForEntity(transferUrl, request, String.class))
                .isInstanceOf(HttpClientErrorException.NotFound.class);
    }

    @Test
    @DisplayName("Should return 400 when transferring to same wallet")
    void shouldReturn400WhenSameWallet() {
        TransferRequest request = new TransferRequest();
        request.setFromWalletId(walletA.getId());
        request.setToWalletId(walletA.getId());
        request.setAmount(BigDecimal.valueOf(50));

        assertThatThrownBy(() ->
                restTemplate.postForEntity(transferUrl, request, String.class))
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
    }

    // ── helpers ──────────────────────────────────────────────────────────

    private Wallet createFundedWallet(String username, int initialBalance) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user = userRepository.save(user);

        CreateWalletRequest walletRequest = new CreateWalletRequest();
        walletRequest.setUserId(user.getId());
        String walletUrl = "http://localhost:" + port + "/wallets";
        Wallet wallet = restTemplate.postForEntity(walletUrl, walletRequest, Wallet.class).getBody();

        AmountRequest depositRequest = new AmountRequest();
        depositRequest.setAmount(BigDecimal.valueOf(initialBalance));
        restTemplate.postForEntity(walletUrl + "/" + wallet.getId() + "/deposit",
                depositRequest, Wallet.class);

        return wallet;
    }

    private BigDecimal getBalance(Wallet wallet) {
        String balanceUrl = "http://localhost:" + port + "/wallets/" + wallet.getId() + "/balance";
        Map response = restTemplate.getForEntity(balanceUrl, Map.class).getBody();
        return new BigDecimal(response.get("balance").toString());
    }
}
