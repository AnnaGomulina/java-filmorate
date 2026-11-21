package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.film.Mpa;

import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Repository
public class MpaDbStorage implements MpaStorage {
    private static final RowMapper<Mpa> MAPPER = (rs, rowNum) ->
            new Mpa(rs.getLong("id"), rs.getString("name"));

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Mpa get(Long id) {
        List<Mpa> mpaList = jdbcTemplate.query("SELECT id, name FROM mpa WHERE id = ?", MAPPER, id);
        return mpaList.isEmpty() ? null : mpaList.get(0);
    }

    @Override
    public Collection<Mpa> getAll() {
        return jdbcTemplate.query("SELECT id, name FROM mpa ORDER BY id", MAPPER);
    }
}
