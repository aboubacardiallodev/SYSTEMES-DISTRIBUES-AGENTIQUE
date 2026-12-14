package dev.aboubacar.bankaccountservice.repository;

import dev.aboubacar.bankaccountservice.entite.BankAccount;
import dev.aboubacar.bankaccountservice.enums.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;

import java.util.List;

@RepositoryRestResource(exported = false)
public interface BankAccountRepository extends JpaRepository<BankAccount,String> {

    @RestResource(path = "byAccountType")
    List<BankAccount> findByAccountType(@Param("t") AccountType accountType);
}
