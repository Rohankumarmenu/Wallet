package com.rs.payments.wallet.controller;

import com.rs.payments.wallet.dto.AmountRequest;
import com.rs.payments.wallet.dto.CreateWalletRequest;
import com.rs.payments.wallet.model.Wallet;
import com.rs.payments.wallet.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/wallets")
@Tag(name = "Wallet Management", description = "APIs for managing user wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @Operation(
            summary = "Create a new wallet for a user",
            description = "Creates a new wallet for the specified user ID with a zero balance.",
            responses = {
                    @ApiResponse(
                            responseCode = "201",
                            description = "Wallet created successfully",
                            content = @Content(schema = @Schema(implementation = Wallet.class))
                    ),
                    @ApiResponse(
                            responseCode = "404",
                            description = "User not found"
                    ),
                    @ApiResponse(responseCode = "404", description = "User not found"),
                    @ApiResponse(responseCode = "400", description = "User already has a wallet")
            }
    )
    @PostMapping
    public ResponseEntity<Wallet> createWallet(@Valid @RequestBody CreateWalletRequest request) {
        Wallet wallet = walletService.createWalletForUser(request.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(wallet);
    }

    @Operation(summary = "Deposit funds into a wallet",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Deposit successful"),
                    @ApiResponse(responseCode = "404", description = "Wallet not found"),
                    @ApiResponse(responseCode = "400", description = "Invalid amount")
            })
    @PostMapping("/{id}/deposit")
    public ResponseEntity<Wallet> deposit(@PathVariable UUID id,
                                          @Valid @RequestBody AmountRequest request) {
        return ResponseEntity.ok(walletService.deposit(id, request.getAmount()));
    }

    @Operation(summary = "Withdraw funds from a wallet",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Withdrawal successful"),
                    @ApiResponse(responseCode = "404", description = "Wallet not found"),
                    @ApiResponse(responseCode = "400", description = "Insufficient funds or invalid amount")
            })
    @PostMapping("/{id}/withdraw")
    public ResponseEntity<Wallet> withdraw(@PathVariable UUID id,
                                           @Valid @RequestBody AmountRequest request) {
        return ResponseEntity.ok(walletService.withdraw(id, request.getAmount()));
    }

    @Operation(summary = "Get wallet balance",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Balance retrieved"),
                    @ApiResponse(responseCode = "404", description = "Wallet not found")
            })
    @GetMapping("/{id}/balance")
    public ResponseEntity<Map<String, BigDecimal>> getBalance(@PathVariable UUID id) {
        return ResponseEntity.ok(Map.of("balance", walletService.getBalance(id)));
    }
}