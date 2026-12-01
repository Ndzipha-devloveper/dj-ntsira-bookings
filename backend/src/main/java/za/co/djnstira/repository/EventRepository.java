package za.co.djnstira.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import za.co.djnstira.api.Database;
import za.co.djnstira.model.Event;

public final class EventRepository {
    private final Database database;

    public EventRepository(Database database) {
        this.database = database;
    }

    public List<Event> findAllByOrderByEventDateAsc() {
        List<Event> events = new ArrayList<>();
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT * FROM events ORDER BY event_date ASC, id ASC");
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                Event event = new Event();
                event.setId(rows.getLong("id"));
                event.setTitle(rows.getString("title"));
                event.setEventDate(rows.getDate("event_date").toLocalDate());
                event.setVenue(rows.getString("venue"));
                event.setCity(rows.getString("city"));
                events.add(event);
            }
            return events;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read events", e);
        }
    }

    public Event save(Event event) {
        String sql = "INSERT INTO events (title, event_date, venue, city) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, event.getTitle());
            statement.setDate(2, java.sql.Date.valueOf(event.getEventDate()));
            statement.setString(3, event.getVenue());
            statement.setString(4, event.getCity());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    event.setId(keys.getLong(1));
                }
            }
            return event;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save event", e);
        }
    }

    public void deleteById(long id) {
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM events WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not delete event", e);
        }
    }
}
