package com.rs.payments.wallet.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class TransferResponse {

    private UUID fromWalletId;
    private UUID toWalletId;
    private BigDecimal amount;
    private LocalDateTime timestamp;

    public TransferResponse(UUID fromWalletId, UUID toWalletId,
                            BigDecimal amount, LocalDateTime timestamp) {
        this.fromWalletId = fromWalletId;
        this.toWalletId = toWalletId;
        this.amount = amount;
        this.timestamp = timestamp;
    }

    public UUID getFromWalletId() { return fromWalletId; }
    public UUID getToWalletId() { return toWalletId; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getTimestamp() { return timestamp; }
}