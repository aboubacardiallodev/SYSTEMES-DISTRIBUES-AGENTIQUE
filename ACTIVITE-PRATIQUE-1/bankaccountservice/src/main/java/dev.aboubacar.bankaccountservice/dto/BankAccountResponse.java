package dev.aboubacar.bankaccountservice.dto;

import dev.aboubacar.bankaccountservice.enums.AccountType;

import java.util.Date;

public record BankAccountResponse(String id, Date createdAt, Double balance, String currency, AccountType accountType) {
}
