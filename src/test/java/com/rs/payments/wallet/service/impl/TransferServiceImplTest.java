package com.rs.payments.wallet.service.impl;

import com.rs.payments.wallet.dto.TransferRequest;
import com.rs.payments.wallet.dto.TransferResponse;
import com.rs.payments.wallet.exception.ResourceNotFoundException;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.repository.TransactionRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceImplTest {

    @Mock private WalletRepository walletRepository;
    @Mock private TransactionRepository transactionRepository;

    @InjectMocks
    private TransferServiceImpl transferService;

    private UUID fromWalletId;
    private UUID toWalletId;
    private Wallet fromWallet;
    private Wallet toWallet;

    @BeforeEach
    void setUp() {
        fromWalletId = UUID.randomUUID();
        toWalletId = UUID.randomUUID();

        fromWallet = new Wallet();
        fromWallet.setId(fromWalletId);
        fromWallet.setBalance(BigDecimal.valueOf(200));

        toWallet = new Wallet();
        toWallet.setId(toWalletId);
        toWallet.setBalance(BigDecimal.valueOf(50));
    }

    @Test
    @DisplayName("Should transfer funds successfully")
    void shouldTransferFunds() {
        when(walletRepository.findByIdWithLock(fromWalletId))
                .thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdWithLock(toWalletId))
                .thenReturn(Optional.of(toWallet));
        when(walletRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        TransferRequest request = new TransferRequest();
        request.setFromWalletId(fromWalletId);
        request.setToWalletId(toWalletId);
        request.setAmount(BigDecimal.valueOf(100));

        TransferResponse response = transferService.transfer(request);

        assertNotNull(response);
        assertEquals(BigDecimal.valueOf(100), fromWallet.getBalance());
        assertEquals(BigDecimal.valueOf(150), toWallet.getBalance());
        verify(transactionRepository, times(2)).save(any());
    }

    @Test
    @DisplayName("Should throw on insufficient funds")
    void shouldThrowOnInsufficientFunds() {
        when(walletRepository.findByIdWithLock(fromWalletId))
                .thenReturn(Optional.of(fromWallet));
        when(walletRepository.findByIdWithLock(toWalletId))
                .thenReturn(Optional.of(toWallet));

        TransferRequest request = new TransferRequest();
        request.setFromWalletId(fromWalletId);
        request.setToWalletId(toWalletId);
        request.setAmount(BigDecimal.valueOf(999));

        assertThrows(IllegalArgumentException.class,
                () -> transferService.transfer(request));
        verify(walletRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw when source wallet not found")
    void shouldThrowWhenSourceWalletNotFound() {
        when(walletRepository.findByIdWithLock(fromWalletId))
                .thenReturn(Optional.empty());

        TransferRequest request = new TransferRequest();
        request.setFromWalletId(fromWalletId);
        request.setToWalletId(toWalletId);
        request.setAmount(BigDecimal.valueOf(50));

        assertThrows(ResourceNotFoundException.class,
                () -> transferService.transfer(request));
    }

    @Test
    @DisplayName("Should throw when same wallet used for transfer")
    void shouldThrowWhenSameWallet() {
        TransferRequest request = new TransferRequest();
        request.setFromWalletId(fromWalletId);
        request.setToWalletId(fromWalletId);
        request.setAmount(BigDecimal.valueOf(50));

        assertThrows(IllegalArgumentException.class,
                () -> transferService.transfer(request));
        verify(walletRepository, never()).findByIdWithLock(any());
    }
}