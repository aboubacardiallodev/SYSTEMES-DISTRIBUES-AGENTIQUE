package dev.aboubacar.bankaccountservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = BankAccountServiceApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OpenApiDocumentationTest {

    @LocalServerPort
    private int port;

    @Test
    void documentsBankAccountOperations() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v3/api-docs")).GET().build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        String document = response.body();
        String collection = "$.paths['/api/bank-accounts']";
        String item = "$.paths['/api/bank-accounts/{id}']";

        assertEquals("List bank accounts", JsonPath.read(document, collection + ".get.summary"));
        assertEquals("Get a bank account", JsonPath.read(document, item + ".get.summary"));
        assertEquals("Create a bank account", JsonPath.read(document, collection + ".post.summary"));
        assertEquals("Update a bank account", JsonPath.read(document, item + ".put.summary"));
        assertEquals("Delete a bank account", JsonPath.read(document, item + ".delete.summary"));

        for (String operation : new String[]{collection + ".post", item + ".put"}) {
            assertEquals(true, JsonPath.read(document, operation + ".requestBody.required"));
            assertEquals("#/components/schemas/BankAccount",
                    JsonPath.read(document, operation + ".requestBody.content['application/json'].schema['$ref']"));
            assertEquals("Invalid or missing request body",
                    JsonPath.read(document, operation + ".responses['400'].description"));
        }
        for (String operation : new String[]{item + ".put", item + ".delete"}) {
            assertEquals("id", JsonPath.read(document, operation + ".parameters[0].name"));
            assertEquals(true, JsonPath.read(document, operation + ".parameters[0].required"));
            assertEquals("Bank account not found or an internal error occurred",
                    JsonPath.read(document, operation + ".responses['500'].description"));
            assertTrue(JsonPath.read(document, operation + ".responses['200'].description").toString().contains("successfully"));
        }
        assertTrue(JsonPath.read(document, item + ".put.description").toString().contains("non-null"));
    }

    @Test
    void bankAccountEndpointsUseService() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        String base = "http://localhost:" + port + "/api/bank-accounts";
        HttpRequest create = HttpRequest.newBuilder(URI.create(base))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"id\":\"client-id\",\"balance\":100,\"currency\":\"MAD\",\"accountType\":\"CURRENT_ACCOUNT\"}"))
                .build();
        HttpResponse<String> created = client.send(create, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, created.statusCode());
        String id = JsonPath.read(created.body(), "$.id");
        assertTrue(!"client-id".equals(id));

        HttpRequest update = HttpRequest.newBuilder(URI.create(base + "/" + id))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"balance\":250}"))
                .build();
        assertEquals(200, client.send(update, HttpResponse.BodyHandlers.ofString()).statusCode());
        HttpResponse<String> fetched = client.send(HttpRequest.newBuilder(URI.create(base + "/" + id)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, fetched.statusCode());
        assertEquals(250.0, ((Number) JsonPath.read(fetched.body(), "$.balance")).doubleValue());
        assertEquals("MAD", JsonPath.read(fetched.body(), "$.currency"));

        HttpRequest delete = HttpRequest.newBuilder(URI.create(base + "/" + id)).DELETE().build();
        assertEquals(200, client.send(delete, HttpResponse.BodyHandlers.ofString()).statusCode());
        assertEquals(500, client.send(HttpRequest.newBuilder(URI.create(base + "/" + id)).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());
    }
}
