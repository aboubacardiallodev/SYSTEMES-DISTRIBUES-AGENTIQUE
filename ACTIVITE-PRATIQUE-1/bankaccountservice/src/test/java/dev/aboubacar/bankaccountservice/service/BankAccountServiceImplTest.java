package dev.aboubacar.bankaccountservice.service;

import dev.aboubacar.bankaccountservice.dto.BankAccountCreateRequest;
import dev.aboubacar.bankaccountservice.dto.BankAccountResponse;
import dev.aboubacar.bankaccountservice.dto.BankAccountUpdateRequest;
import dev.aboubacar.bankaccountservice.entite.BankAccount;
import dev.aboubacar.bankaccountservice.enums.AccountType;
import dev.aboubacar.bankaccountservice.mapper.BankAccountMapper;
import dev.aboubacar.bankaccountservice.repository.BankAccountRepository;
import dev.aboubacar.bankaccountservice.service.BankAccountService;
import dev.aboubacar.bankaccountservice.service.impl.BankAccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("BankAccountServiceImplTest")
class BankAccountServiceImplTest {

    private BankAccountRepository repository;
    private BankAccountService service;

    @BeforeEach
    void setUp() {
        repository = mock(BankAccountRepository.class);
        service = new BankAccountServiceImpl(repository, Mappers.getMapper(BankAccountMapper.class));
    }

    @Test
    void listsAndFindsAccounts() {
        BankAccount account = BankAccount.builder().id("account-1").build();
        when(repository.findAll()).thenReturn(List.of(account));
        when(repository.findById("account-1")).thenReturn(Optional.of(account));

        BankAccountResponse expected = new BankAccountResponse("account-1", null, null, null, null);
        assertEquals(List.of(expected), service.bankAccounts());
        assertEquals(expected, service.getBankAccountById("account-1"));
    }

    @Test
    void createsAccountWithGeneratedId() {
        BankAccountCreateRequest request = new BankAccountCreateRequest(150.0, "MAD", AccountType.CURRENT_ACCOUNT);
        when(repository.save(any(BankAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        long before = System.currentTimeMillis();
        BankAccountResponse response = service.saveBankAccount(request);
        long after = System.currentTimeMillis();
        assertDoesNotThrow(() -> UUID.fromString(response.id()));
        assertNotNull(response.createdAt());
        assertTrue(response.createdAt().getTime() >= before && response.createdAt().getTime() <= after);
        assertEquals(150.0, response.balance());
        assertEquals("MAD", response.currency());
        assertEquals(AccountType.CURRENT_ACCOUNT, response.accountType());
        verify(repository).save(any(BankAccount.class));
    }

    @Test
    void updatesMutableFields() {
        Date createdAt = new Date(123456L);
        BankAccount existing = BankAccount.builder().id("account-1").createdAt(createdAt)
                .balance(100.0).currency("MAD").accountType(AccountType.CURRENT_ACCOUNT).build();
        BankAccountUpdateRequest update = new BankAccountUpdateRequest(250.0, "EUR", AccountType.SAVING_ACCOUNT);
        when(repository.findById("account-1")).thenReturn(Optional.of(existing));

        service.updateBankAccount("account-1", update);

        assertEquals("account-1", existing.getId());
        assertEquals(createdAt, existing.getCreatedAt());
        assertEquals(250.0, existing.getBalance());
        assertEquals("EUR", existing.getCurrency());
        assertEquals(AccountType.SAVING_ACCOUNT, existing.getAccountType());
        verify(repository).save(existing);

    }

    @Test
    void deletesExistingAccount() {
        when(repository.findById("account-1")).thenReturn(Optional.of(new BankAccount()));
        service.deleteBankAccount("account-1");
        verify(repository).deleteById("account-1");
    }

    @Test
    void rejectsOperationsOnMissingAccount() {
        when(repository.findById("missing")).thenReturn(Optional.empty());

        for (Runnable operation : List.<Runnable>of(
                () -> service.getBankAccountById("missing"),
                () -> service.updateBankAccount("missing", new BankAccountUpdateRequest(100.0, "MAD", AccountType.CURRENT_ACCOUNT)),
                () -> service.deleteBankAccount("missing"))) {
            RuntimeException exception = assertThrows(RuntimeException.class, operation::run);
            assertEquals("Bank account with id missing not found", exception.getMessage());
        }
        verify(repository, never()).save(any());
        verify(repository, never()).deleteById(any());
    }
}
