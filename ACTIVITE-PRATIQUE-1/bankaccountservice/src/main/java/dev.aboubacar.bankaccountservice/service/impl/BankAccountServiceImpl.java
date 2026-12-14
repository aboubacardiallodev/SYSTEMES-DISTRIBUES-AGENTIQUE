package dev.aboubacar.bankaccountservice.service.impl;

import dev.aboubacar.bankaccountservice.dto.BankAccountCreateRequest;
import dev.aboubacar.bankaccountservice.dto.BankAccountResponse;
import dev.aboubacar.bankaccountservice.dto.BankAccountUpdateRequest;
import dev.aboubacar.bankaccountservice.entite.BankAccount;
import dev.aboubacar.bankaccountservice.mapper.BankAccountMapper;
import dev.aboubacar.bankaccountservice.repository.BankAccountRepository;
import dev.aboubacar.bankaccountservice.service.BankAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Validated
public class BankAccountServiceImpl implements BankAccountService {

    private final BankAccountRepository bankAccountRepository;
    private final BankAccountMapper bankAccountMapper;

    @Override
    public List<BankAccountResponse> bankAccounts() {
        return bankAccountMapper.toResponses(bankAccountRepository.findAll());
    }

    @Override
    public BankAccountResponse saveBankAccount(BankAccountCreateRequest request) {
        BankAccount bankAccount = bankAccountMapper.toEntity(request);
        bankAccount.setId(UUID.randomUUID().toString());
        bankAccount.setCreatedAt(new Date());
        return bankAccountMapper.toResponse(bankAccountRepository.save(bankAccount));
    }

    @Override
    public BankAccountResponse getBankAccountById(String id) {
        return bankAccountMapper.toResponse(findAccount(id));
    }

    @Override
    @Transactional
    public void updateBankAccount(String id, BankAccountUpdateRequest bankAccount) {
        BankAccount existingBankAccount = findAccount(id);
        bankAccountMapper.updateEntity(bankAccount, existingBankAccount);
        bankAccountRepository.save(existingBankAccount);
    }

    @Override
    @Transactional
    public void deleteBankAccount(String id) {
        findAccount(id);
        bankAccountRepository.deleteById(id);
    }

    private BankAccount findAccount(String id) {
        return bankAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(String.format("Bank account with id %s not found", id)));
    }
}
