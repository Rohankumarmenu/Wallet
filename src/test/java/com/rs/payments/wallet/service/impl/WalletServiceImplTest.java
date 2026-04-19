package com.rs.payments.wallet.service.impl;

import com.rs.payments.wallet.exception.ResourceNotFoundException;
import com.rs.payments.wallet.model.Transaction;
import com.rs.payments.wallet.model.User;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.repository.TransactionRepository;
import com.rs.payments.wallet.repository.UserRepository;
import com.rs.payments.wallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class   WalletServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private WalletServiceImpl walletService;




    private UUID userId;
    private UUID walletId;
    private User user;
    private Wallet wallet;

   /* @Test
    @DisplayName("Should create wallet for existing user")
    void shouldCreateWalletForExistingUser() {
        // Given
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        // The service saves the user, which cascades to wallet. 
        // We mock save to return the user.
        when(userRepository.save(user)).thenReturn(user);

        // When
        Wallet result = walletService.createWalletForUser(userId);

        // Then
        assertNotNull(result);
        assertEquals(BigDecimal.ZERO, result.getBalance());
        assertEquals(walletService.createWalletForUser(userId).getBalance(), BigDecimal.ZERO);
        
        // Verify interactions
        verify(userRepository, times(2)).findById(userId); // Called twice due to second assert
        verify(userRepository, times(2)).save(user);
    }*/

    @Test
    @DisplayName("Should throw exception when user not found")
    void shouldThrowExceptionWhenUserNotFound() {
        // Given
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> walletService.createWalletForUser(userId));
        verify(userRepository, never()).save(any());
    }


    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        walletId = UUID.randomUUID();
        user = new User();
        user.setId(userId);
        user.setUsername("testuser");
        user.setEmail("test@example.com");

        wallet = new Wallet();
        wallet.setId(walletId);
        wallet.setUser(user);
        wallet.setBalance(BigDecimal.valueOf(100));
    }

    // ── createWalletForUser ──────────────────────────────────────────────

    @Test
    @DisplayName("Should create wallet for existing user")
    void shouldCreateWalletForExistingUser() {
        /*when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(walletRepository.existsByUser(user)).thenReturn(false);
        when(walletRepository.save(any(Wallet.class))).thenReturn(wallet);

        Wallet result = walletService.createWalletForUser(userId);

        assertNotNull(result);
        assertEquals(BigDecimal.ZERO, result.getBalance());
        verify(walletRepository).save(any(Wallet.class));*/

        Wallet expectedWallet = new Wallet();
        expectedWallet.setId(UUID.randomUUID());
        expectedWallet.setBalance(BigDecimal.ZERO);
        expectedWallet.setUser(user);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(walletRepository.existsByUser(user)).thenReturn(false);
        when(walletRepository.save(any(Wallet.class))).thenReturn(expectedWallet);

        Wallet result = walletService.createWalletForUser(userId);
        assertNotNull(result);
        assertEquals(BigDecimal.ZERO, result.getBalance());
        verify(userRepository, times(1)).findById(userId);
        verify(walletRepository, times(1)).save(any(Wallet.class));
    }

    @Test
    @DisplayName("Should throw exception when user not found")
    void shouldThrowWhenUserNotFound() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> walletService.createWalletForUser(userId));
        verify(walletRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw when user already has a wallet")
    void shouldThrowWhenUserAlreadyHasWallet() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(walletRepository.existsByUser(user)).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> walletService.createWalletForUser(userId));
        verify(walletRepository, never()).save(any());
    }

    // ── deposit ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("Should deposit amount and create transaction")
    void shouldDepositAmount() {
        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any())).thenReturn(wallet);

        Wallet result = walletService.deposit(walletId, BigDecimal.valueOf(50));

        assertEquals(BigDecimal.valueOf(150), result.getBalance());
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Should throw when wallet not found on deposit")
    void shouldThrowWhenWalletNotFoundOnDeposit() {
        when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> walletService.deposit(walletId, BigDecimal.valueOf(50)));
    }

    // ── withdraw ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("Should withdraw amount and create transaction")
    void shouldWithdrawAmount() {
        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(any())).thenReturn(wallet);

        Wallet result = walletService.withdraw(walletId, BigDecimal.valueOf(40));

        assertEquals(BigDecimal.valueOf(60), result.getBalance());
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Should throw on insufficient funds")
    void shouldThrowOnInsufficientFunds() {
        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        assertThrows(IllegalArgumentException.class,
                () -> walletService.withdraw(walletId, BigDecimal.valueOf(999)));
        verify(walletRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw when wallet not found on withdraw")
    void shouldThrowWhenWalletNotFoundOnWithdraw() {
        when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> walletService.withdraw(walletId, BigDecimal.valueOf(50)));
    }

    // ── getBalance ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Should return balance for existing wallet")
    void shouldReturnBalance() {
        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        BigDecimal balance = walletService.getBalance(walletId);

        assertEquals(BigDecimal.valueOf(100), balance);
    }

    @Test
    @DisplayName("Should throw when wallet not found on getBalance")
    void shouldThrowWhenWalletNotFoundOnGetBalance() {
        when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> walletService.getBalance(walletId));
    }
}
