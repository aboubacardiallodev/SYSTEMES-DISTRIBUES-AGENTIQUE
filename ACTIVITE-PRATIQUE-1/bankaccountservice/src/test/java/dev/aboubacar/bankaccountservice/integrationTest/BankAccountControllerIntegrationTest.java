package dev.aboubacar.bankaccountservice.integrationTest;

import com.jayway.jsonpath.JsonPath;
import dev.aboubacar.bankaccountservice.entite.BankAccount;
import dev.aboubacar.bankaccountservice.enums.AccountType;
import dev.aboubacar.bankaccountservice.repository.BankAccountRepository;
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
        TestResponse response = send("POST", "",
                "{\"id\":\"client-id\",\"balance\":150.5,\"currency\":\"MAD\",\"accountType\":\"CURRENT_ACCOUNT\"}");

        assertEquals(200, response.statusCode());
        String id = JsonPath.read(response.body(), "$.id");
        assertNotEquals("client-id", id);
        assertDoesNotThrow(() -> UUID.fromString(id));
        BankAccount saved = repository.findById(id).orElseThrow();
        assertEquals(150.5, saved.getBalance());
        assertEquals("MAD", saved.getCurrency());
        assertEquals(AccountType.CURRENT_ACCOUNT, saved.getAccountType());
        assertNull(saved.getCreatedAt());
        assertEquals(150.5, ((Number) JsonPath.read(response.body(), "$.balance")).doubleValue());
        assertEquals("MAD", JsonPath.read(response.body(), "$.currency"));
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
    void updatesOnlyProvidedFieldsAndKeepsIdentityAndCreationDate() {
        BankAccount existing = account("account-1");
        repository.save(existing);

        TestResponse response = send("PUT", "/account-1",
                "{\"id\":\"ignored\",\"createdAt\":\"2020-01-01T00:00:00.000Z\",\"balance\":250,\"accountType\":\"SAVING_ACCOUNT\"}");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().isEmpty());
        BankAccount updated = repository.findById("account-1").orElseThrow();
        assertEquals(existing.getCreatedAt(), updated.getCreatedAt());
        assertEquals(250.0, updated.getBalance());
        assertEquals("MAD", updated.getCurrency());
        assertEquals(AccountType.SAVING_ACCOUNT, updated.getAccountType());
        assertFalse(repository.existsById("ignored"));

        assertEquals(200, send("PUT", "/account-1", "{\"currency\":\"EUR\"}").statusCode());
        BankAccount updatedCurrency = repository.findById("account-1").orElseThrow();
        assertEquals("EUR", updatedCurrency.getCurrency());
        assertEquals(250.0, updatedCurrency.getBalance());
        assertEquals(AccountType.SAVING_ACCOUNT, updatedCurrency.getAccountType());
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
    void missingAccountsReturnCurrentServerErrorWithoutChangingDatabase() {
        repository.save(account("account-1"));

        assertEquals(500, send("GET", "/missing", null).statusCode());
        assertEquals(500, send("PUT", "/missing", "{\"balance\":500}").statusCode());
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
