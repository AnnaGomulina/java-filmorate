
package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.Operation;

import java.util.Collection;

@RequiredArgsConstructor
@Repository
public class EventDbStorage implements EventStorage {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void addEvent(Event event) {
        String query = "INSERT INTO event(timestamp, user_id, event_type, operation, entity_id) "
                + "VALUES (?, ?, ?, ?, ?)";

        jdbcTemplate.update(
                query,
                event.getTimestamp(),
                event.getUserId(),
                event.getEventType().name(),
                event.getOperation().name(),
                event.getEntityId()
        );
    }

    @Override
    public Collection<Event> getFeed(Long userId) {
        String query = "SELECT e.* FROM event e "
                + "WHERE e.user_id = ? "
                + "OR e.user_id IN ("
                + "SELECT f.to_user_id FROM friendship f "
                + "WHERE f.from_user_id = ?"
                + ") "
                + "ORDER BY e.event_id ASC";

        return jdbcTemplate.query(query, (rs, rowNum) -> new Event(
                rs.getLong("event_id"),
                rs.getLong("timestamp"),
                rs.getLong("user_id"),
                EventType.valueOf(rs.getString("event_type")),
                Operation.valueOf(rs.getString("operation")),
                rs.getLong("entity_id")
        ), userId, userId);
    }
}
