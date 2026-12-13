package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.film.Director;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Repository
public class DirectorDbStorage implements DirectorStorage {
    private static final RowMapper<Director> MAPPER = (rs, rowNum) ->
            new Director(rs.getLong("id"), rs.getString("name"));

    private final JdbcTemplate jdbcTemplate;

    @Override
    public long put(Director director) {
        String query = "INSERT INTO director(name) VALUES(?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
            preparedStatement.setString(1, director.getName());
            return preparedStatement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    @Override
    public Director update(Director director) {
        jdbcTemplate.update("UPDATE director SET name = ? WHERE id = ?", director.getName(), director.getId());
        return get(director.getId());
    }

    @Override
    public boolean containsKey(Long id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM director WHERE id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    @Override
    public Director get(Long id) {
        List<Director> directors = jdbcTemplate.query("SELECT id, name FROM director WHERE id = ?", MAPPER, id);
        return directors.isEmpty() ? null : directors.get(0);
    }

    @Override
    public Collection<Director> getAll() {
        return jdbcTemplate.query("SELECT id, name FROM director ORDER BY id", MAPPER);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM film_director WHERE director_id = ?", id);
        jdbcTemplate.update("DELETE FROM director WHERE id = ?", id);
    }
}
