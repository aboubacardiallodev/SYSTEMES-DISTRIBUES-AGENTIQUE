package dev.aboubacar.bankaccountservice.service.impl;

import dev.aboubacar.bankaccountservice.entite.BankAccount;
import dev.aboubacar.bankaccountservice.repository.BankAccountRepository;
import dev.aboubacar.bankaccountservice.service.BankAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BankAccountServiceImpl implements BankAccountService {

    private final BankAccountRepository bankAccountRepository;

    @Override
    public List<BankAccount> bankAccounts() {
        return bankAccountRepository.findAll();
    }

    @Override
    public BankAccount saveBankAccount(BankAccount bankAccount) {
        bankAccount.setId(UUID.randomUUID().toString());
        return bankAccountRepository.save(bankAccount);
    }

    @Override
    public BankAccount getBankAccountById(String id) {
        return bankAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(String.format("Bank account with id %s not found", id)));
    }

    @Override
    @Transactional
    public void updateBankAccount(String id, BankAccount bankAccount) {
        BankAccount existingBankAccount = getBankAccountById(id);

        if (bankAccount.getBalance() != null) existingBankAccount.setBalance(bankAccount.getBalance());
        if (bankAccount.getCurrency() != null) existingBankAccount.setCurrency(bankAccount.getCurrency());
        if (bankAccount.getAccountType() != null) existingBankAccount.setAccountType(bankAccount.getAccountType());

        bankAccountRepository.save(existingBankAccount);
    }

    @Override
    @Transactional
    public void deleteBankAccount(String id) {
        getBankAccountById(id);
        bankAccountRepository.deleteById(id);
    }
}
