package dev.aboubacar.bankaccountservice.service;

import dev.aboubacar.bankaccountservice.entite.BankAccount;

import java.util.List;

public interface BankAccountService {

    List<BankAccount> bankAccounts();

    BankAccount saveBankAccount(BankAccount bankAccount);

    BankAccount getBankAccountById(String id);

    void updateBankAccount(String id, BankAccount bankAccount);

    void deleteBankAccount(String id);
}