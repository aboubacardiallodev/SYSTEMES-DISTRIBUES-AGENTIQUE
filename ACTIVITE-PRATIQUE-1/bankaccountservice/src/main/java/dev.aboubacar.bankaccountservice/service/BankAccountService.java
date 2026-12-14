package dev.aboubacar.bankaccountservice.service;

import dev.aboubacar.bankaccountservice.dto.BankAccountCreateRequest;
import dev.aboubacar.bankaccountservice.dto.BankAccountResponse;
import dev.aboubacar.bankaccountservice.dto.BankAccountUpdateRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public interface BankAccountService {

    List<BankAccountResponse> bankAccounts();

    BankAccountResponse saveBankAccount(@NotNull @Valid BankAccountCreateRequest bankAccount);

    BankAccountResponse getBankAccountById(String id);

    void updateBankAccount(String id, @NotNull @Valid BankAccountUpdateRequest bankAccount);

    void deleteBankAccount(String id);
}