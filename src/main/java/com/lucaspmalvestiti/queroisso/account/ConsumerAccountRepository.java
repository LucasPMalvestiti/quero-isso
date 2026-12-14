package com.lucaspmalvestiti.queroisso.account;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ConsumerAccountRepository extends JpaRepository<ConsumerAccount, UUID> {

    @Query("SELECT c FROM ConsumerAccount c WHERE LOWER(c.email) = LOWER(:email)")
    Optional<ConsumerAccount> findByEmailIgnoreCase(String email);

}
