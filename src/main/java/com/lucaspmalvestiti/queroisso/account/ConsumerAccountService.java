package com.lucaspmalvestiti.queroisso.account;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

@Service
public class ConsumerAccountService {

    private final ConsumerAccountRepository accountRepository;

    private final PasswordEncoder passwordEncoder;

    public ConsumerAccountService(
            ConsumerAccountRepository accountRepository,
            PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public ConsumerAccount createAccount(String email, String password) {
        try {
            ConsumerAccount account = new ConsumerAccount(email, passwordEncoder.encode(password));
            return accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException ex) {
            if (isDuplicateEmailViolation(ex)) {
                throw new EmailAlreadyExistsException();
            }
            throw ex;
        }
    }

    private boolean isDuplicateEmailViolation(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof PSQLException postgresException) {
                ServerErrorMessage error = postgresException.getServerErrorMessage();
                if ("23505".equals(postgresException.getSQLState())
                        && error != null
                        && "ux_consumer_accounts_email_lower".equals(error.getConstraint())) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }
}
