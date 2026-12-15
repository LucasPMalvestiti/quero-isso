package com.lucaspmalvestiti.queroisso.account.authentication;

import com.lucaspmalvestiti.queroisso.account.ConsumerAccount;
import com.lucaspmalvestiti.queroisso.account.ConsumerAccountRepository;

import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class ConsumerDetailsService implements UserDetailsService {

    private final ConsumerAccountRepository accountRepository;

    public ConsumerDetailsService(ConsumerAccountRepository repository) {
        this.accountRepository = repository;
    }

    @Override
    public UserDetails loadUserByUsername(@NonNull String email) throws UsernameNotFoundException {
        ConsumerAccount account = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found"));
        return new ConsumerPrincipal(account);
    }

}
