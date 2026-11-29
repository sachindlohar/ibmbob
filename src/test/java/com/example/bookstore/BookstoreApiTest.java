package com.example.bookstore;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
    "JWT_SECRET=test-secret-test-secret-test-secret-123",
    "app.admin-email=admin@example.com",
    "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class BookstoreApiTest {
    private static final String PASSWORD = "correct-horse-battery";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private ResultActions send(String method, String path, String token, String body) throws Exception {
        var req = method.equals("POST") ? post(path) : get(path);
        req.contentType(MediaType.APPLICATION_JSON);
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (body != null) req.content(body);
        return mvc.perform(req);
    }

    private String login(String email) throws Exception {
        send("POST", "/api/auth/register", null, "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD));
        String res = send("POST", "/api/auth/login", null, "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("token").asText();
    }

    private long createBook(String adminToken, String isbn, int stock) throws Exception {
        String body = """
                {"title":"Dune","author":"Frank Herbert","isbn":"%s","priceCents":1599,"stock":%d}
                """.formatted(isbn, stock);
        String res = send("POST", "/api/books", adminToken, body)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    private long stockOf(long bookId) throws Exception {
        String res = send("GET", "/api/books/" + bookId, null, null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("stock").asLong();
    }

    @Test
    void registerValidatesAndRejectsDuplicates() throws Exception {
        send("POST", "/api/auth/register", null, "{\"email\":\"x\",\"password\":\"short\"}")
                .andExpect(status().isBadRequest());
        String ok = "{\"email\":\"dup@example.com\",\"password\":\"%s\"}".formatted(PASSWORD);
        send("POST", "/api/auth/register", null, ok).andExpect(status().isCreated());
        send("POST", "/api/auth/register", null, ok).andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordGivesGenericUnauthorized() throws Exception {
        login("a@example.com");
        send("POST", "/api/auth/login", null, "{\"email\":\"a@example.com\",\"password\":\"wrong-password-1\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid credentials"));
    }

    @Test
    void onlyAdminCanCreateBooksButAnyoneCanRead() throws Exception {
        String customer = login("cust@example.com");
        String admin = login("admin@example.com");
        String body = "{\"title\":\"T\",\"author\":\"A\",\"isbn\":\"9781111111111\",\"priceCents\":100,\"stock\":1}";
        send("POST", "/api/books", null, body).andExpect(status().isUnauthorized());
        send("POST", "/api/books", customer, body).andExpect(status().isForbidden());
        send("POST", "/api/books", admin, body).andExpect(status().isCreated());
        send("POST", "/api/books", admin, body).andExpect(status().isConflict());
        send("GET", "/api/books?q=T", null, null).andExpect(status().isOk());
        send("POST", "/api/books", admin, body.replace("9781111111111", "1")).andExpect(status().isBadRequest());
    }

    @Test
    void searchTreatsLikeWildcardsLiterally() throws Exception {
        send("GET", "/api/books?q=%25", null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void ordersDecrementStockRejectOversellAndRollBack() throws Exception {
        String admin = login("admin@example.com");
        String user = login("buyer@example.com");
        long a = createBook(admin, "9782222222221", 3);
        long b = createBook(admin, "9782222222222", 1);

        String tooMuch = "{\"items\":[{\"bookId\":%d,\"quantity\":2},{\"bookId\":%d,\"quantity\":2}]}".formatted(a, b);
        send("POST", "/api/orders", user, tooMuch).andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(3, stockOf(a), "first line must be rolled back");

        String ok = "{\"items\":[{\"bookId\":%d,\"quantity\":2}]}".formatted(a);
        String res = send("POST", "/api/orders", user, ok)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalCents").value(2 * 1599))
                .andReturn().getResponse().getContentAsString();
        JsonNode order = json.readTree(res);
        org.junit.jupiter.api.Assertions.assertTrue(order.get("id").asLong() > 0);
        org.junit.jupiter.api.Assertions.assertEquals(1, stockOf(a));

        send("GET", "/api/orders", user, null).andExpect(jsonPath("$", hasSize(1)));
        send("GET", "/api/orders", login("other@example.com"), null).andExpect(jsonPath("$", hasSize(0)));
        send("GET", "/api/orders", null, null).andExpect(status().isUnauthorized());
    }

    @Test
    void malformedJsonReturnsGeneric400() throws Exception {
        send("POST", "/api/auth/login", null, "{bad").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid request"));
    }
}
