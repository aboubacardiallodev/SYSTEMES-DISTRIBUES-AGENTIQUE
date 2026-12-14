package dev.aboubacar.bankaccountservice.entite;

import dev.aboubacar.bankaccountservice.enums.AccountType;
import org.springframework.data.rest.core.config.Projection;

@Projection(name = "accountProjection", types = BankAccount.class)
public interface AccountProjection {
    public String getId();
    public AccountType getAccountType();
    public Double getBalance();
    public String getCurrency();
}
