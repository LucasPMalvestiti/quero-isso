package com.lucaspmalvestiti.queroisso.account;

import com.lucaspmalvestiti.queroisso.account.authentication.ConsumerPrincipal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
public class ConsumerAccountController {

    private final ConsumerAccountService consumerAccountService;

    public ConsumerAccountController(ConsumerAccountService consumerAccountService) {
        this.consumerAccountService = consumerAccountService;
    }

    @PostMapping("/api/consumers")
    public ResponseEntity<ConsumerAccountResponse> registerConsumer(
            @Valid @RequestBody RegisterConsumerRequest request) {
        ConsumerAccount consumerAccount = consumerAccountService
                .createAccount(request.getEmail(), request.getPassword());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(consumerAccount));
    }

    @GetMapping("/api/consumers/me")
    public ResponseEntity<ConsumerProfileResponse> getCurrentConsumer(
            @AuthenticationPrincipal ConsumerPrincipal principal) {
        if (principal == null)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        ConsumerProfileResponse consumerProfileResponse = new ConsumerProfileResponse(
                principal.getUuid(), principal.getUsername());
        return ResponseEntity.ok(consumerProfileResponse);
    }

    private ConsumerAccountResponse toResponse(ConsumerAccount consumerAccount) {
        return new ConsumerAccountResponse(
                consumerAccount.getId(),
                consumerAccount.getEmail(),
                consumerAccount.getCreatedAt()
        );
    }

}
