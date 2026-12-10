package com.lucaspmalvestiti.queroisso.account;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ConsumerAccountRepository extends JpaRepository<ConsumerAccount, UUID> {



}
