package za.co.djnstira.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ApiServerTest {
    private static final String ADMIN_KEY = "test-admin-key";

    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private ApiServer server;
    private URI baseUri;

    @BeforeEach
    void startServer() throws Exception {
        String databaseName = UUID.randomUUID().toString().replace("-", "");
        Database database = new Database(
                "jdbc:h2:mem:" + databaseName + ";DB_CLOSE_DELAY=-1",
                "sa",
                "",
                "org.h2.Driver");
        server = new ApiServer(new InetSocketAddress("127.0.0.1", 0), database, ADMIN_KEY);
        server.start();
        baseUri = URI.create("http://127.0.0.1:" + server.port());
    }

    @AfterEach
    void stopServer() {
        server.close();
    }

    @Test
    void bookingIsValidatedPersistedAndReturnedWithCreatedStatus() throws Exception {
        String body = """
                {
                  "customerName": "Avery Smith",
                  "email": "avery@example.com",
                  "phone": "+27123456789",
                  "eventType": "Wedding",
                  "eventDate": "%s",
                  "eventLocation": "Cape Town",
                  "message": "Please share your rates"
                }
                """.formatted(LocalDate.now().plusDays(5));

        HttpResponse<String> created = request("POST", "/api/bookings", body, null, null);
        assertEquals(201, created.statusCode());
        assertEquals("Booking request received",
                objectMapper.readTree(created.body()).get("message").asText());

        HttpResponse<String> listed = request(
                "GET", "/api/admin/bookings", null, ADMIN_KEY, null);
        JsonNode booking = objectMapper.readTree(listed.body()).get(0);
        assertEquals(200, listed.statusCode());
        assertEquals("Avery Smith", booking.get("customerName").asText());
        assertEquals("NEW", booking.get("status").asText());
        assertTrue(booking.get("id").asLong() > 0);

        HttpResponse<String> deleted = request(
                "DELETE", "/api/admin/bookings/" + booking.get("id").asLong(),
                null, ADMIN_KEY, null);
        assertEquals(204, deleted.statusCode());
        assertEquals(0, objectMapper.readTree(request(
                "GET", "/api/admin/bookings", null, ADMIN_KEY, null).body()).size());
    }

    @Test
    void adminEndpointRejectsMissingAndIncorrectKeys() throws Exception {
        HttpResponse<String> missing = request(
                "GET", "/api/admin/bookings", null, null, null);
        HttpResponse<String> incorrect = request(
                "GET", "/api/admin/bookings", null, "wrong-key", null);

        assertEquals(401, missing.statusCode());
        assertEquals(401, incorrect.statusCode());
        assertEquals("Invalid admin key",
                objectMapper.readTree(incorrect.body()).get("message").asText());
    }

    @Test
    void invalidBookingReturnsFieldError() throws Exception {
        HttpResponse<String> response = request(
                "POST",
                "/api/bookings",
                """
                        {"customerName":"","email":"invalid"}
                        """,
                null,
                null);

        assertEquals(400, response.statusCode());
        assertTrue(objectMapper.readTree(response.body())
                .get("message").asText().startsWith("customerName:"));
    }

    @Test
    void eventsAreReturnedInDateOrderAndIgnoreClientIds() throws Exception {
        String laterDate = LocalDate.now().plusDays(10).toString();
        String soonerDate = LocalDate.now().plusDays(2).toString();
        HttpResponse<String> later = request("POST", "/api/admin/events",
                """
                        {"id":999,"title":"Later","eventDate":"%s"}
                        """.formatted(laterDate),
                ADMIN_KEY, null);
        HttpResponse<String> sooner = request("POST", "/api/admin/events",
                """
                        {"title":"Sooner","eventDate":"%s"}
                        """.formatted(soonerDate),
                ADMIN_KEY, null);
        assertEquals(200, later.statusCode());
        assertEquals(200, sooner.statusCode());

        JsonNode events = objectMapper.readTree(
                request("GET", "/api/events", null, null, null).body());
        assertEquals("Sooner", events.get(0).get("title").asText());
        assertNotEquals(999, events.get(1).get("id").asLong());

        HttpResponse<String> deleted = request(
                "DELETE", "/api/admin/events/" + events.get(0).get("id").asLong(),
                null, ADMIN_KEY, null);
        assertEquals(204, deleted.statusCode());
        assertEquals(1, objectMapper.readTree(
                request("GET", "/api/events", null, null, null).body()).size());
    }

    @Test
    void tracksCanBeCreatedListedAndDeleted() throws Exception {
        HttpResponse<String> created = request(
                "POST",
                "/api/admin/tracks",
                """
                        {"title":"Late Night Mix","audioUrl":"https://example.com/mix.mp3"}
                        """,
                ADMIN_KEY,
                null);
        assertEquals(200, created.statusCode());
        JsonNode track = objectMapper.readTree(created.body());
        assertTrue(track.get("id").asLong() > 0);

        JsonNode listed = objectMapper.readTree(
                request("GET", "/api/tracks", null, null, null).body());
        assertEquals("Late Night Mix", listed.get(0).get("title").asText());

        HttpResponse<String> deleted = request(
                "DELETE", "/api/admin/tracks/" + track.get("id").asLong(),
                null, ADMIN_KEY, null);
        assertEquals(204, deleted.statusCode());
        assertEquals(0, objectMapper.readTree(
                request("GET", "/api/tracks", null, null, null).body()).size());
    }

    @Test
    void allowedFrontendOriginReceivesCorsHeader() throws Exception {
        HttpResponse<String> response = request(
                "GET", "/api/events", null, null, "http://localhost:5500");

        assertEquals("http://localhost:5500",
                response.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
    }

    private HttpResponse<String> request(
            String method, String path, String body, String adminKey, String origin)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(baseUri.resolve(path));
        if (adminKey != null) {
            builder.header("X-Admin-Key", adminKey);
        }
        if (origin != null) {
            builder.header("Origin", origin);
        }
        if (body != null) {
            builder.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
