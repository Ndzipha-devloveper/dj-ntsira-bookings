package za.co.djnstira.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import za.co.djnstira.model.Booking;
import za.co.djnstira.model.Event;
import za.co.djnstira.model.Track;
import za.co.djnstira.repository.BookingRepository;
import za.co.djnstira.repository.EventRepository;
import za.co.djnstira.repository.TrackRepository;

public final class ApiServer implements AutoCloseable {
    private static final int MAX_REQUEST_BYTES = 1_048_576;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Set<String> ALLOWED_ORIGINS = Set.of(
            "http://localhost:5500",
            "http://127.0.0.1:5500",
            "http://localhost:3000",
            "http://127.0.0.1:3000");
    private static final System.Logger LOGGER = System.getLogger(ApiServer.class.getName());

    private final HttpServer server;
    private final ExecutorService executor;
    private final BookingRepository bookings;
    private final EventRepository events;
    private final TrackRepository tracks;
    private final String adminKey;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public ApiServer(InetSocketAddress address, Database database, String adminKey)
            throws IOException {
        this.server = HttpServer.create(address, 0);
        this.executor = Executors.newFixedThreadPool(
                Math.max(4, Math.min(16, Runtime.getRuntime().availableProcessors())));
        this.bookings = new BookingRepository(database);
        this.events = new EventRepository(database);
        this.tracks = new TrackRepository(database);
        this.adminKey = adminKey;
        server.setExecutor(executor);
        server.createContext("/api", this::handle);
    }

    public void start() {
        server.start();
    }

    public int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
        executor.shutdown();
    }

    private void handle(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            if ("OPTIONS".equals(method)) {
                send(exchange, 204, null);
            } else if ("GET".equals(method) && "/api/events".equals(path)) {
                sendJson(exchange, 200, events.findAllByOrderByEventDateAsc());
            } else if ("GET".equals(method) && "/api/tracks".equals(path)) {
                sendJson(exchange, 200, tracks.findAll());
            } else if ("POST".equals(method) && "/api/bookings".equals(path)) {
                createBooking(exchange);
            } else if ("GET".equals(method) && "/api/admin/bookings".equals(path)) {
                requireAdmin(exchange);
                sendJson(exchange, 200, bookings.findAll());
            } else if (path.startsWith("/api/admin/bookings/")
                    && "DELETE".equals(method)) {
                requireAdmin(exchange);
                bookings.deleteById(parseId(path, "/api/admin/bookings/"));
                send(exchange, 204, null);
            } else if ("POST".equals(method) && "/api/admin/events".equals(path)) {
                Event event = readJson(exchange, Event.class);
                validateEvent(event);
                requireAdmin(exchange);
                event.setId(null);
                sendJson(exchange, 200, events.save(event));
            } else if (path.startsWith("/api/admin/events/")
                    && "DELETE".equals(method)) {
                requireAdmin(exchange);
                events.deleteById(parseId(path, "/api/admin/events/"));
                send(exchange, 204, null);
            } else if ("POST".equals(method) && "/api/admin/tracks".equals(path)) {
                Track track = readJson(exchange, Track.class);
                validateTrack(track);
                requireAdmin(exchange);
                track.setId(null);
                sendJson(exchange, 200, tracks.save(track));
            } else if (path.startsWith("/api/admin/tracks/")
                    && "DELETE".equals(method)) {
                requireAdmin(exchange);
                tracks.deleteById(parseId(path, "/api/admin/tracks/"));
                send(exchange, 204, null);
            } else if (isKnownPath(path)) {
                sendJson(exchange, 405, Map.of("message", "Method not allowed"));
            } else {
                sendJson(exchange, 404, Map.of("message", "Not found"));
            }
        } catch (ApiException e) {
            sendJson(exchange, e.status, Map.of("message", e.getMessage()));
        } catch (JsonProcessingException e) {
            sendJson(exchange, 400, Map.of("message", "Invalid JSON"));
        } catch (Exception e) {
            LOGGER.log(System.Logger.Level.ERROR, "API request failed", e);
            sendJson(exchange, 500, Map.of("message", "Internal server error"));
        } finally {
            exchange.close();
        }
    }

    private void createBooking(HttpExchange exchange) throws IOException {
        Booking booking = readJson(exchange, Booking.class);
        validateBooking(booking);
        booking.setId(null);
        booking.setStatus("NEW");
        bookings.save(booking);
        sendJson(exchange, 201, Map.of("message", "Booking request received"));
    }

    private <T> T readJson(HttpExchange exchange, Class<T> type)
            throws IOException {
        byte[] body = exchange.getRequestBody().readNBytes(MAX_REQUEST_BYTES + 1);
        if (body.length > MAX_REQUEST_BYTES) {
            throw new ApiException(413, "Request body is too large");
        }
        return objectMapper.readValue(body, type);
    }

    private void sendJson(HttpExchange exchange, int status, Object body)
            throws IOException {
        byte[] bytes = objectMapper.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static void send(HttpExchange exchange, int status, byte[] body)
            throws IOException {
        exchange.sendResponseHeaders(status, body == null ? -1 : body.length);
        if (body != null) {
            exchange.getResponseBody().write(body);
        }
    }

    private void requireAdmin(HttpExchange exchange) {
        String suppliedKey = exchange.getRequestHeaders().getFirst("X-Admin-Key");
        if (suppliedKey == null || !MessageDigest.isEqual(
                suppliedKey.getBytes(StandardCharsets.UTF_8),
                adminKey.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(401, "Invalid admin key");
        }
    }

    private static long parseId(String path, String prefix) {
        String value = path.substring(prefix.length());
        try {
            long id = Long.parseLong(value);
            if (id < 1) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException e) {
            throw new ApiException(400, "Invalid id");
        }
    }

    private static void validateBooking(Booking booking) {
        required("customerName", booking.getCustomerName());
        maxLength("customerName", booking.getCustomerName(), 100);
        required("email", booking.getEmail());
        if (!EMAIL_PATTERN.matcher(booking.getEmail()).matches()) {
            throw invalid("email: must be a well-formed email address");
        }
        maxLength("email", booking.getEmail(), 150);
        required("phone", booking.getPhone());
        maxLength("phone", booking.getPhone(), 30);
        required("eventType", booking.getEventType());
        maxLength("eventType", booking.getEventType(), 60);
        if (booking.getEventDate() == null) {
            throw invalid("eventDate: must not be null");
        }
        if (booking.getEventDate().isBefore(java.time.LocalDate.now())) {
            throw invalid("eventDate: must be a date in the present or in the future");
        }
        required("eventLocation", booking.getEventLocation());
        maxLength("eventLocation", booking.getEventLocation(), 180);
        maxLength("message", booking.getMessage(), 1500);
    }

    private static void validateEvent(Event event) {
        required("title", event.getTitle());
        maxLength("title", event.getTitle(), 140);
        if (event.getEventDate() == null) {
            throw invalid("eventDate: must not be null");
        }
        maxLength("venue", event.getVenue(), 140);
        maxLength("city", event.getCity(), 100);
    }

    private static void validateTrack(Track track) {
        required("title", track.getTitle());
        maxLength("title", track.getTitle(), 140);
        maxLength("category", track.getCategory(), 80);
        required("audioUrl", track.getAudioUrl());
        maxLength("audioUrl", track.getAudioUrl(), 1000);
        maxLength("description", track.getDescription(), 500);
    }

    private static void required(String field, String value) {
        if (value == null || value.isBlank()) {
            throw invalid(field + ": must not be blank");
        }
    }

    private static void maxLength(String field, String value, int maximum) {
        if (value != null && value.length() > maximum) {
            throw invalid(field + ": size must be between 0 and " + maximum);
        }
    }

    private static ApiException invalid(String message) {
        return new ApiException(400, message);
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        if (origin != null && ALLOWED_ORIGINS.contains(origin)) {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", origin);
            exchange.getResponseHeaders().set("Vary", "Origin");
            exchange.getResponseHeaders().set(
                    "Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
            exchange.getResponseHeaders().set(
                    "Access-Control-Allow-Headers", "Content-Type, X-Admin-Key");
        }
    }

    private static boolean isKnownPath(String path) {
        return "/api/events".equals(path)
                || "/api/tracks".equals(path)
                || "/api/bookings".equals(path)
                || "/api/admin/bookings".equals(path)
                || path.startsWith("/api/admin/bookings/")
                || "/api/admin/events".equals(path)
                || path.startsWith("/api/admin/events/")
                || "/api/admin/tracks".equals(path)
                || path.startsWith("/api/admin/tracks/");
    }

    private static final class ApiException extends RuntimeException {
        private final int status;

        private ApiException(int status, String message) {
            super(message);
            this.status = status;
        }
    }
}
