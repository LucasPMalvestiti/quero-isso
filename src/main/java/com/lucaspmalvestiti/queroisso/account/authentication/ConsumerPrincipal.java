package com.lucaspmalvestiti.queroisso.account.authentication;

import com.lucaspmalvestiti.queroisso.account.ConsumerAccount;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;
import java.util.UUID;

public class ConsumerPrincipal extends User {
    //On security context, a Principal represents a user identity associated with an authentication
    private final UUID uuid;

    public ConsumerPrincipal(ConsumerAccount account) {
        super(account.getEmail(),
              account.getPasswordHash(),
              List.of(new SimpleGrantedAuthority("ROLE_CONSUMER"))
        );
        this.uuid = account.getId();
    }

    public UUID getUuid() {
        return uuid;
    }
}
