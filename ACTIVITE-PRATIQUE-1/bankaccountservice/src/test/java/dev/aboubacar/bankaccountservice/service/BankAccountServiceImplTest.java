package dev.aboubacar.bankaccountservice.service;

import dev.aboubacar.bankaccountservice.entite.BankAccount;
import dev.aboubacar.bankaccountservice.enums.AccountType;
import dev.aboubacar.bankaccountservice.repository.BankAccountRepository;
import dev.aboubacar.bankaccountservice.service.BankAccountService;
import dev.aboubacar.bankaccountservice.service.impl.BankAccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
        service = new BankAccountServiceImpl(repository);
    }

    @Test
    void listsAndFindsAccounts() {
        BankAccount account = BankAccount.builder().id("account-1").build();
        when(repository.findAll()).thenReturn(List.of(account));
        when(repository.findById("account-1")).thenReturn(Optional.of(account));

        assertEquals(List.of(account), service.bankAccounts());
        assertSame(account, service.getBankAccountById("account-1"));
    }

    @Test
    void createsAccountWithGeneratedId() {
        BankAccount account = BankAccount.builder().id("client-id").build();
        when(repository.save(account)).thenReturn(account);

        assertSame(account, service.saveBankAccount(account));
        assertDoesNotThrow(() -> UUID.fromString(account.getId()));
        assertNotEquals("client-id", account.getId());
        verify(repository).save(account);
    }

    @Test
    void updatesOnlyNonNullMutableFields() {
        Date createdAt = new Date(123456L);
        BankAccount existing = BankAccount.builder().id("account-1").createdAt(createdAt)
                .balance(100.0).currency("MAD").accountType(AccountType.CURRENT_ACCOUNT).build();
        BankAccount update = BankAccount.builder().id("ignored").createdAt(new Date())
                .balance(250.0).accountType(AccountType.SAVING_ACCOUNT).build();
        when(repository.findById("account-1")).thenReturn(Optional.of(existing));

        service.updateBankAccount("account-1", update);

        assertEquals("account-1", existing.getId());
        assertEquals(createdAt, existing.getCreatedAt());
        assertEquals(250.0, existing.getBalance());
        assertEquals("MAD", existing.getCurrency());
        assertEquals(AccountType.SAVING_ACCOUNT, existing.getAccountType());
        verify(repository).save(existing);

        service.updateBankAccount("account-1", BankAccount.builder().currency("EUR").build());
        assertEquals("EUR", existing.getCurrency());
        assertEquals(250.0, existing.getBalance());
        assertEquals(AccountType.SAVING_ACCOUNT, existing.getAccountType());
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
                () -> service.updateBankAccount("missing", new BankAccount()),
                () -> service.deleteBankAccount("missing"))) {
            RuntimeException exception = assertThrows(RuntimeException.class, operation::run);
            assertEquals("Bank account with id missing not found", exception.getMessage());
        }
        verify(repository, never()).save(any());
        verify(repository, never()).deleteById(any());
    }
}
