package com.rs.payments.wallet.service.impl;

import com.rs.payments.wallet.dto.TransferRequest;
import com.rs.payments.wallet.dto.TransferResponse;
import com.rs.payments.wallet.exception.ResourceNotFoundException;
import com.rs.payments.wallet.model.Transaction;
import com.rs.payments.wallet.model.TransactionType;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.repository.TransactionRepository;
import com.rs.payments.wallet.repository.WalletRepository;
import com.rs.payments.wallet.service.TransferService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class TransferServiceImpl implements TransferService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    public TransferServiceImpl(WalletRepository walletRepository,
                               TransactionRepository transactionRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Override
    @Transactional
    public TransferResponse transfer(TransferRequest request) {

        if (request.getFromWalletId().equals(request.getToWalletId())) {
            throw new IllegalArgumentException("Cannot transfer to the same wallet");
        }

        // Lock both wallets to prevent concurrent modification
        Wallet fromWallet = walletRepository.findByIdWithLock(request.getFromWalletId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Source wallet not found: " + request.getFromWalletId()));

        Wallet toWallet = walletRepository.findByIdWithLock(request.getToWalletId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Destination wallet not found: " + request.getToWalletId()));

        // Check sufficient funds
        if (fromWallet.getBalance().compareTo(request.getAmount()) < 0) {
            throw new IllegalArgumentException("Insufficient funds for transfer");
        }

        // Deduct from sender
        fromWallet.setBalance(fromWallet.getBalance().subtract(request.getAmount()));
        walletRepository.save(fromWallet);

        // Add to receiver
        toWallet.setBalance(toWallet.getBalance().add(request.getAmount()));
        walletRepository.save(toWallet);

        LocalDateTime now = LocalDateTime.now();

        // Create TRANSFER_OUT transaction record for sender
        Transaction outTx = new Transaction();
        outTx.setWallet(fromWallet);
        outTx.setAmount(request.getAmount());
        outTx.setType(TransactionType.TRANSFER_OUT);
        outTx.setDescription("Transfer to wallet " + toWallet.getId());
        outTx.setTimestamp(now);
        transactionRepository.save(outTx);

        // Create TRANSFER_IN transaction record for receiver
        Transaction inTx = new Transaction();
        inTx.setWallet(toWallet);
        inTx.setAmount(request.getAmount());
        inTx.setType(TransactionType.TRANSFER_IN);
        inTx.setDescription("Transfer from wallet " + fromWallet.getId());
        inTx.setTimestamp(now);
        transactionRepository.save(inTx);

        return new TransferResponse(
                fromWallet.getId(),
                toWallet.getId(),
                request.getAmount(),
                now
        );
    }
}