package za.co.djnstira.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import za.co.djnstira.api.Database;
import za.co.djnstira.model.Booking;

public final class BookingRepository {
    private final Database database;

    public BookingRepository(Database database) {
        this.database = database;
    }

    public Booking save(Booking booking) {
        String sql = "INSERT INTO bookings "
                + "(customer_name, email, phone, event_type, event_date, event_location, "
                + "message, status, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        if (booking.getCreatedAt() == null) {
            booking.setCreatedAt(java.time.LocalDateTime.now());
        }

        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, booking.getCustomerName());
            statement.setString(2, booking.getEmail());
            statement.setString(3, booking.getPhone());
            statement.setString(4, booking.getEventType());
            statement.setDate(5, java.sql.Date.valueOf(booking.getEventDate()));
            statement.setString(6, booking.getEventLocation());
            statement.setString(7, booking.getMessage());
            statement.setString(8, booking.getStatus());
            statement.setTimestamp(9, Timestamp.valueOf(booking.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    booking.setId(keys.getLong(1));
                }
            }
            return booking;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save booking", e);
        }
    }

    public List<Booking> findAll() {
        List<Booking> bookings = new ArrayList<>();
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT * FROM bookings ORDER BY id");
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                Booking booking = new Booking();
                booking.setId(rows.getLong("id"));
                booking.setCustomerName(rows.getString("customer_name"));
                booking.setEmail(rows.getString("email"));
                booking.setPhone(rows.getString("phone"));
                booking.setEventType(rows.getString("event_type"));
                booking.setEventDate(rows.getDate("event_date").toLocalDate());
                booking.setEventLocation(rows.getString("event_location"));
                booking.setMessage(rows.getString("message"));
                booking.setStatus(rows.getString("status"));
                booking.setCreatedAt(rows.getTimestamp("created_at").toLocalDateTime());
                bookings.add(booking);
            }
            return bookings;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read bookings", e);
        }
    }

    public void deleteById(long id) {
        delete("bookings", id);
    }

    private void delete(String table, long id) {
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM " + table + " WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not delete " + table, e);
        }
    }
}
