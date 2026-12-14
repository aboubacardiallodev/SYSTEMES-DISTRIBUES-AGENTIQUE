package dev.aboubacar.bankaccountservice.dto;

import dev.aboubacar.bankaccountservice.enums.AccountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BankAccountUpdateRequest(

        @NotNull(message = "Le solde est obligatoire")
        Double balance,

        @NotNull(message = "La devise est obligatoire")
        @NotBlank(message = "La devise ne peut pas être vide")
        String currency,

        @NotNull(message = "Le type de compte est obligatoire")
        AccountType accountType) {
}
