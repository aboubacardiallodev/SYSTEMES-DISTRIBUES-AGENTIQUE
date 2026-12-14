package dev.aboubacar.bankaccountservice.controller;

import dev.aboubacar.bankaccountservice.entite.BankAccount;
import dev.aboubacar.bankaccountservice.service.BankAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "api/bank-accounts")
@Tag(name = "Bank accounts", description = "Operations for managing bank accounts")
public class BankAccountController {

    private final BankAccountService bankAccountService;

    @GetMapping
    @Operation(summary = "List bank accounts", description = "Returns all bank accounts.")
    @ApiResponse(responseCode = "200", description = "Bank accounts retrieved successfully",
            content = @Content(mediaType = "application/json",
                    array = @ArraySchema(schema = @Schema(implementation = BankAccount.class))))
    public List<BankAccount> bankAccounts() {
        return bankAccountService.bankAccounts();
    }

    @PostMapping
    @Operation(summary = "Create a bank account",
            description = "Saves a bank account with a generated identifier; the creation date is not generated automatically.")
    @ApiResponse(responseCode = "200", description = "Bank account saved successfully",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = BankAccount.class)))
    @ApiResponse(responseCode = "400", description = "Invalid or missing request body", content = @Content)
    public BankAccount saveBankAccount(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Bank account to save", required = true,
                    content = @Content(schema = @Schema(implementation = BankAccount.class)))
            @RequestBody BankAccount bankAccount) {

        return bankAccountService.saveBankAccount(bankAccount);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a bank account", description = "Returns a bank account by its identifier.")
    @ApiResponse(responseCode = "200", description = "Bank account retrieved successfully",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = BankAccount.class)))
    @ApiResponse(responseCode = "404", description = "Bank account not found", content = @Content)
    @ApiResponse(responseCode = "500", description = "Bank account not found or an internal error occurred", content = @Content)
    public BankAccount getBankAccountById(
            @Parameter(description = "Bank account identifier", required = true, example = "account-123")
            @PathVariable(name = "id") String id) {
        return bankAccountService.getBankAccountById(id);
    }


    @PutMapping("/{id}")
    @Operation(summary = "Update a bank account",
            description = "Updates the non-null balance, currency and account type fields. The identifier and creation date in the body are ignored.")
    @ApiResponse(responseCode = "200", description = "Bank account updated successfully", content = @Content)
    @ApiResponse(responseCode = "404", description = "Bank account not found", content = @Content)
    @ApiResponse(responseCode = "400", description = "Invalid or missing request body", content = @Content)
    @ApiResponse(responseCode = "500", description = "Bank account not found or an internal error occurred", content = @Content)
    public void updateBankAccount(
            @Parameter(description = "Bank account identifier", required = true, example = "account-123")
            @PathVariable(name = "id") String id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Fields to update", required = true,
                    content = @Content(schema = @Schema(implementation = BankAccount.class)))
            @RequestBody BankAccount bankAccount) {

        bankAccountService.updateBankAccount(id, bankAccount);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a bank account", description = "Deletes a bank account by its identifier.")
    @ApiResponse(responseCode = "200", description = "Bank account deleted successfully", content = @Content)
    @ApiResponse(responseCode = "404", description = "Bank account not found", content = @Content)
    @ApiResponse(responseCode = "500", description = "Bank account not found or an internal error occurred",
            content = @Content)
    public void deleteBankAccount(
            @Parameter(description = "Bank account identifier", required = true, example = "account-123")
            @PathVariable(name = "id") String id) {

        bankAccountService.deleteBankAccount(id);
    }
}
