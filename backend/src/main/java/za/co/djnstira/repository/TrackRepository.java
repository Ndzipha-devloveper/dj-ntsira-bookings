package za.co.djnstira.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import za.co.djnstira.api.Database;
import za.co.djnstira.model.Track;

public final class TrackRepository {
    private final Database database;

    public TrackRepository(Database database) {
        this.database = database;
    }

    public List<Track> findAll() {
        List<Track> tracks = new ArrayList<>();
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT * FROM tracks ORDER BY id");
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                Track track = new Track();
                track.setId(rows.getLong("id"));
                track.setTitle(rows.getString("title"));
                track.setCategory(rows.getString("category"));
                track.setAudioUrl(rows.getString("audio_url"));
                track.setDescription(rows.getString("description"));
                tracks.add(track);
            }
            return tracks;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read tracks", e);
        }
    }

    public Track save(Track track) {
        String sql = "INSERT INTO tracks (title, category, audio_url, description) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, track.getTitle());
            statement.setString(2, track.getCategory());
            statement.setString(3, track.getAudioUrl());
            statement.setString(4, track.getDescription());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    track.setId(keys.getLong(1));
                }
            }
            return track;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save track", e);
        }
    }

    public void deleteById(long id) {
        try (Connection connection = database.openConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM tracks WHERE id = ?")) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Could not delete track", e);
        }
    }
}
