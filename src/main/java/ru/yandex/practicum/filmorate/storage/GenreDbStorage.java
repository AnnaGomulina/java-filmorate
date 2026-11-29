package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.film.Genre;

import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Repository
public class GenreDbStorage implements GenreStorage {
    private static final RowMapper<Genre> MAPPER = (rs, rowNum) ->
            new Genre(rs.getLong("id"), rs.getString("name"));

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Genre get(Long id) {
        List<Genre> genres = jdbcTemplate.query("SELECT id, name FROM genre WHERE id = ?", MAPPER, id);
        return genres.isEmpty() ? null : genres.get(0);
    }

    @Override
    public Collection<Genre> getAll() {
        return jdbcTemplate.query("SELECT id, name FROM genre ORDER BY id", MAPPER);
    }
}
