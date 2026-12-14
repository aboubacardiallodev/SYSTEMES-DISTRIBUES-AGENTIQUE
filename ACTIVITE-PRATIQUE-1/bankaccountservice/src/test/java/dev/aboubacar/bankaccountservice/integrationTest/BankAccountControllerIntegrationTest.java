package dev.aboubacar.bankaccountservice.integrationTest;

import com.jayway.jsonpath.JsonPath;
import dev.aboubacar.bankaccountservice.entite.BankAccount;
import dev.aboubacar.bankaccountservice.enums.AccountType;
import dev.aboubacar.bankaccountservice.repository.BankAccountRepository;
import dev.aboubacar.bankaccountservice.dto.BankAccountUpdateRequest;
import dev.aboubacar.bankaccountservice.dto.BankAccountCreateRequest;
import dev.aboubacar.bankaccountservice.service.BankAccountService;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class BankAccountControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private BankAccountRepository repository;

    @Autowired
    private BankAccountService service;

    private RestClient client;

    @BeforeEach
    void clearAccounts() {
        repository.deleteAll();
        client = RestClient.create("http://localhost:" + port + "/api/bank-accounts");
    }

    @Test
    void listsAccountsFromDatabase() {
        TestResponse emptyResponse = send("GET", "", null);
        assertEquals(200, emptyResponse.statusCode());
        assertEquals(0, ((List<?>) JsonPath.read(emptyResponse.body(), "$")).size());
        repository.save(account("account-1"));
        repository.save(account("account-2"));

        TestResponse response = send("GET", "", null);

        assertEquals(200, response.statusCode());
        List<String> ids = JsonPath.read(response.body(), "$[*].id");
        assertEquals(2, ids.size());
        assertTrue(ids.containsAll(List.of("account-1", "account-2")));
    }

    @Test
    void createsAccountWithGeneratedIdAndPersistsFields() {
        repository.save(account("client-id"));
        long before = System.currentTimeMillis();
        TestResponse response = send("POST", "",
                "{\"id\":\"client-id\",\"createdAt\":\"2020-01-01T00:00:00.000Z\",\"balance\":150.5,\"currency\":\"MAD\",\"accountType\":\"CURRENT_ACCOUNT\"}");
        long after = System.currentTimeMillis();

        assertEquals(200, response.statusCode());
        String id = JsonPath.read(response.body(), "$.id");
        assertNotEquals("client-id", id);
        assertDoesNotThrow(() -> UUID.fromString(id));
        BankAccount saved = repository.findById(id).orElseThrow();
        assertEquals(150.5, saved.getBalance());
        assertEquals("MAD", saved.getCurrency());
        assertEquals(AccountType.CURRENT_ACCOUNT, saved.getAccountType());
        assertNotNull(saved.getCreatedAt());
        assertTrue(saved.getCreatedAt().getTime() >= before && saved.getCreatedAt().getTime() <= after);
        assertEquals(100.0, repository.findById("client-id").orElseThrow().getBalance());
        assertEquals(2, repository.count());
        assertEquals(150.5, ((Number) JsonPath.read(response.body(), "$.balance")).doubleValue());
        assertEquals("MAD", JsonPath.read(response.body(), "$.currency"));
        assertEquals("CURRENT_ACCOUNT", JsonPath.read(response.body(), "$.accountType"));
        assertNotNull(JsonPath.read(response.body(), "$.createdAt"));
        TestResponse fetched = send("GET", "/" + id, null);
        assertEquals(200, fetched.statusCode());
        String createdAt = JsonPath.read(response.body(), "$.createdAt");
        assertEquals(createdAt, JsonPath.read(fetched.body(), "$.createdAt"));
    }

    @Test
    void retrievesAccountById() {
        repository.save(account("account-1"));

        TestResponse response = send("GET", "/account-1", null);

        assertEquals(200, response.statusCode());
        assertEquals("account-1", JsonPath.read(response.body(), "$.id"));
        assertEquals(100.0, ((Number) JsonPath.read(response.body(), "$.balance")).doubleValue());
        assertEquals("MAD", JsonPath.read(response.body(), "$.currency"));
        assertEquals("CURRENT_ACCOUNT", JsonPath.read(response.body(), "$.accountType"));
    }

    @Test
    void updatesAllFieldsAndKeepsIdentityAndCreationDate() {
        BankAccount existing = account("account-1");
        repository.save(existing);

        TestResponse response = send("PUT", "/account-1",
                "{\"id\":\"ignored\",\"createdAt\":\"2020-01-01T00:00:00.000Z\",\"balance\":250,\"currency\":\"EUR\",\"accountType\":\"SAVING_ACCOUNT\"}");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().isEmpty());
        BankAccount updated = repository.findById("account-1").orElseThrow();
        assertEquals(existing.getCreatedAt(), updated.getCreatedAt());
        assertEquals(250.0, updated.getBalance());
        assertEquals("EUR", updated.getCurrency());
        assertEquals(AccountType.SAVING_ACCOUNT, updated.getAccountType());
        assertFalse(repository.existsById("ignored"));

    }

    @Test
    void rejectsNullOrMissingUpdateFieldsWithoutModifyingAccount() {
        BankAccount existing = account("account-1");
        repository.save(existing);
        for (String body : List.of(
                "{}",
                "{\"balance\":null,\"currency\":\"EUR\",\"accountType\":\"SAVING_ACCOUNT\"}",
                "{\"balance\":250,\"currency\":null,\"accountType\":\"SAVING_ACCOUNT\"}",
                "{\"balance\":250,\"currency\":\"EUR\",\"accountType\":null}",
                "{\"currency\":\"EUR\",\"accountType\":\"SAVING_ACCOUNT\"}",
                "{\"balance\":250,\"accountType\":\"SAVING_ACCOUNT\"}",
                "{\"balance\":250,\"currency\":\"EUR\"}")) {
            assertEquals(400, send("PUT", "/account-1", body).statusCode(), body);
            BankAccount unchanged = repository.findById("account-1").orElseThrow();
            assertEquals(100.0, unchanged.getBalance());
            assertEquals("MAD", unchanged.getCurrency());
            assertEquals(AccountType.CURRENT_ACCOUNT, unchanged.getAccountType());
            assertEquals(existing.getCreatedAt(), unchanged.getCreatedAt());
        }
    }

    @Test
    void rejectsNullOrMissingCreateFieldsWithoutSaving() {
        repository.save(account("existing"));
        for (String body : List.of(
                "{}",
                "{\"balance\":null,\"currency\":\"EUR\",\"accountType\":\"SAVING_ACCOUNT\"}",
                "{\"balance\":250,\"currency\":null,\"accountType\":\"SAVING_ACCOUNT\"}",
                "{\"balance\":250,\"currency\":\"EUR\",\"accountType\":null}",
                "{\"currency\":\"EUR\",\"accountType\":\"SAVING_ACCOUNT\"}",
                "{\"balance\":250,\"accountType\":\"SAVING_ACCOUNT\"}",
                "{\"balance\":250,\"currency\":\"EUR\"}")) {
            assertEquals(400, send("POST", "", body).statusCode(), body);
            assertEquals(1, repository.count());
            assertEquals(100.0, repository.findById("existing").orElseThrow().getBalance());
        }
    }

    @Test
    void rejectsInvalidServiceCreatesBeforeSaving() {
        for (BankAccountCreateRequest request : List.of(
                new BankAccountCreateRequest(null, "EUR", AccountType.SAVING_ACCOUNT),
                new BankAccountCreateRequest(250.0, null, AccountType.SAVING_ACCOUNT),
                new BankAccountCreateRequest(250.0, "EUR", null))) {
            assertThrows(ConstraintViolationException.class, () -> service.saveBankAccount(request));
            assertEquals(0, repository.count());
        }
        assertThrows(ConstraintViolationException.class, () -> service.saveBankAccount(null));
        assertEquals(0, repository.count());
    }

    @Test
    void reportsValidationMessagesForCreateAndUpdate() {
        for (String method : List.of("POST", "PUT")) {
            String path = method.equals("POST") ? "" : "/account-1";
            TestResponse response = send(method, path, "{}");
            assertEquals(400, response.statusCode());
            assertEquals("Le solde est obligatoire", JsonPath.read(response.body(), "$.errors.balance[0]"));
            List<String> currencyErrors = JsonPath.read(response.body(), "$.errors.currency");
            assertEquals(2, currencyErrors.size());
            assertTrue(currencyErrors.containsAll(List.of("La devise est obligatoire", "La devise ne peut pas être vide")));
            assertEquals("Le type de compte est obligatoire", JsonPath.read(response.body(), "$.errors.accountType[0]"));

            TestResponse singleError = send(method, path, "{\"balance\":0,\"currency\":\"MAD\"}");
            assertEquals(400, singleError.statusCode());
            java.util.Map<?, ?> errors = JsonPath.read(singleError.body(), "$.errors");
            assertEquals(1, errors.size());
            assertEquals("Le type de compte est obligatoire", JsonPath.read(singleError.body(), "$.errors.accountType[0]"));
        }
        assertEquals(0, repository.count());
    }

    @Test
    void rejectsBlankCurrencyForCreateAndUpdate() {
        repository.save(account("account-1"));
        for (String method : List.of("POST", "PUT")) {
            String path = method.equals("POST") ? "" : "/account-1";
            for (String currency : List.of("", "   ")) {
                String body = "{\"balance\":250,\"currency\":\"" + currency + "\",\"accountType\":\"SAVING_ACCOUNT\"}";
                TestResponse response = send(method, path, body);
                assertEquals(400, response.statusCode());
                assertEquals("La devise ne peut pas être vide", JsonPath.read(response.body(), "$.errors.currency[0]"));
                assertEquals(1, repository.count());
                assertEquals("MAD", repository.findById("account-1").orElseThrow().getCurrency());
            }
        }
    }

    @Test
    void rejectsInvalidServiceUpdatesBeforeDatabaseChanges() {
        repository.save(account("account-1"));
        assertThrows(ConstraintViolationException.class,
                () -> service.updateBankAccount("account-1", new BankAccountUpdateRequest(null, "EUR", AccountType.SAVING_ACCOUNT)));
        assertThrows(ConstraintViolationException.class, () -> service.updateBankAccount("account-1", null));
        BankAccount unchanged = repository.findById("account-1").orElseThrow();
        assertEquals(100.0, unchanged.getBalance());
        assertEquals("MAD", unchanged.getCurrency());
        assertEquals(AccountType.CURRENT_ACCOUNT, unchanged.getAccountType());
    }

    @Test
    void deletesExistingAccount() {
        repository.save(account("account-1"));

        TestResponse response = send("DELETE", "/account-1", null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().isEmpty());
        assertFalse(repository.existsById("account-1"));
    }

    @Test
    void repositoryRestEndpointsAreNotExposed() {
        TestResponse response = client.get()
                .uri("http://localhost:" + port + "/bankAccounts")
                .exchange((request, result) -> new TestResponse(
                        result.getStatusCode().value(), new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8)));
        assertEquals(404, response.statusCode());
        TestResponse searchResponse = client.get()
                .uri("http://localhost:" + port + "/bankAccounts/search/byAccountType?t=CURRENT_ACCOUNT")
                .exchange((request, result) -> new TestResponse(
                        result.getStatusCode().value(), new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8)));
        assertEquals(404, searchResponse.statusCode());
    }

    @Test
    void missingAccountsReturnCurrentServerErrorWithoutChangingDatabase() {
        repository.save(account("account-1"));

        assertEquals(500, send("GET", "/missing", null).statusCode());
        assertEquals(500, send("PUT", "/missing", "{\"balance\":500,\"currency\":\"MAD\",\"accountType\":\"CURRENT_ACCOUNT\"}").statusCode());
        assertEquals(500, send("DELETE", "/missing", null).statusCode());
        assertEquals(1, repository.count());
        assertEquals(100.0, repository.findById("account-1").orElseThrow().getBalance());
    }

    @Test
    void invalidAndMissingBodiesReturnBadRequest() {
        repository.save(account("account-1"));

        assertEquals(400, send("POST", "", "{").statusCode());
        assertEquals(400, send("POST", "", null).statusCode());
        assertEquals(400, send("PUT", "/account-1", "{\"accountType\":\"INVALID\"}").statusCode());
        assertEquals(400, send("PUT", "/account-1", null).statusCode());
        assertEquals(1, repository.count());
        assertEquals(100.0, repository.findById("account-1").orElseThrow().getBalance());
    }

    private BankAccount account(String id) {
        return BankAccount.builder().id(id).createdAt(new Date(123456000L))
                .balance(100.0).currency("MAD").accountType(AccountType.CURRENT_ACCOUNT).build();
    }

    private TestResponse send(String method, String path, String body) {
        RestClient.RequestBodySpec request = client.method(HttpMethod.valueOf(method)).uri(path);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.exchange((httpRequest, response) -> new TestResponse(
                response.getStatusCode().value(), new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8)));
    }

    private record TestResponse(int statusCode, String body) {
    }
}
