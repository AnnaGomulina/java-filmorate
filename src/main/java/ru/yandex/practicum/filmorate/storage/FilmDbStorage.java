package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.film.Director;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.model.film.Genre;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Repository
public class FilmDbStorage implements FilmStorage {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Override
    @Transactional
    public long put(Film film) {
        String query = "INSERT INTO film(name, description, release_date, duration, mpa_id) VALUES(?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
            preparedStatement.setString(1, film.getName());
            preparedStatement.setString(2, film.getDescription());
            preparedStatement.setDate(3, Date.valueOf(film.getReleaseDate()));
            preparedStatement.setLong(4, film.getDuration());
            if (film.getMpa() == null) {
                preparedStatement.setNull(5, Types.INTEGER);
            } else {
                preparedStatement.setLong(5, film.getMpa().getId());
            }
            return preparedStatement;
        }, keyHolder);
        long id = keyHolder.getKey().longValue();
        saveGenres(id, film.getGenres());
        saveDirectors(id, film.getDirectors());
        return id;
    }

    @Override
    @Transactional
    public Film update(Film film) {
        jdbcTemplate.update(
                "UPDATE film SET name = ?, description = ?, release_date = ?, duration = ?, mpa_id = ? WHERE id = ?",
                film.getName(), film.getDescription(), film.getReleaseDate(), film.getDuration(),
                film.getMpa() == null ? null : film.getMpa().getId(), film.getId());
        jdbcTemplate.update("DELETE FROM film_genre WHERE film_id = ?", film.getId());
        saveGenres(film.getId(), film.getGenres());
        jdbcTemplate.update("DELETE FROM film_director WHERE film_id = ?", film.getId());
        saveDirectors(film.getId(), film.getDirectors());
        return get(film.getId());
    }

    @Override
    public boolean containsKey(Long id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM film WHERE id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    @Override
    public Film get(Long id) {
        String query = "SELECT f.*, m.name AS mpa_name FROM film f "
                + "LEFT JOIN mpa m ON f.mpa_id = m.id WHERE f.id = ?";
        Film film = jdbcTemplate.queryForObject(query, new FilmRowMapper(), id);
        return enrich(film);
    }

    @Override
    public Collection<Film> getAll() {
        String query = "SELECT f.*, m.name AS mpa_name FROM film f LEFT JOIN mpa m ON f.mpa_id = m.id";
        return jdbcTemplate.query(query, new FilmRowMapper()).stream()
                .map(this::enrich)
                .toList();
    }

    @Override
    public Collection<Film> getPopular(Long genreId, Integer year, Long count) {
        String idsQuery = """
                SELECT f.id
                FROM film f
                LEFT JOIN film_like fl ON fl.film_id = f.id
                WHERE (? IS NULL OR EXISTS (SELECT 1 FROM film_genre fg
                                             WHERE fg.film_id = f.id AND fg.genre_id = ?))
                  AND (? IS NULL OR YEAR(f.release_date) = ?)
                GROUP BY f.id
                ORDER BY COUNT(fl.user_id) DESC, f.id
                LIMIT ?""";
        List<Long> ids = jdbcTemplate.queryForList(idsQuery, Long.class, genreId, genreId, year, year, count);
        if (ids.isEmpty()) {
            return List.of();
        }
        String filmsQuery = """
                SELECT f.*, m.name AS mpa_name
                FROM film f
                LEFT JOIN mpa m ON f.mpa_id = m.id
                WHERE f.id IN (:ids)""";
        List<Film> films = namedParameterJdbcTemplate.query(filmsQuery, Map.of("ids", ids), new FilmRowMapper());
        Map<Long, Film> filmById = new HashMap<>();
        for (Film film : films) {
            filmById.put(film.getId(), enrich(film));
        }
        return ids.stream().map(filmById::get).toList();
    }

    @Override
    public void addLike(Long filmId, Long userId) {
        jdbcTemplate.update("MERGE INTO film_like(film_id, user_id) KEY(film_id, user_id) VALUES(?, ?)",
                filmId, userId);
    }

    @Override
    public void removeLike(Long filmId, Long userId) {
        jdbcTemplate.update("DELETE FROM film_like WHERE film_id = ? AND user_id = ?", filmId, userId);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        jdbcTemplate.update("DELETE FROM film_genre WHERE film_id = ?", id);
        jdbcTemplate.update("DELETE FROM film_like WHERE film_id = ?", id);
        jdbcTemplate.update("DELETE FROM film WHERE id = ?", id);
    }

    @Override
    public Collection<Film> search(String query, Set<String> by) {
        List<String> conditions = new ArrayList<>();
        List<Object> parameters = new ArrayList<>();
        String searchPattern = "%" + query.toLowerCase(Locale.ROOT) + "%";

        if (by.contains("title")) {
            conditions.add("LOWER(f.name) LIKE ?");
            parameters.add(searchPattern);
        }
        if (by.contains("director")) {
            conditions.add("EXISTS (SELECT 1 FROM film_director fd "
                    + "JOIN director d ON d.id = fd.director_id "
                    + "WHERE fd.film_id = f.id AND LOWER(d.name) LIKE ?)");
            parameters.add(searchPattern);
        }

        String querySql = "SELECT f.*, m.name AS mpa_name FROM film f "
                + "LEFT JOIN mpa m ON f.mpa_id = m.id WHERE "
                + String.join(" OR ", conditions)
                + " ORDER BY (SELECT COUNT(*) FROM film_like fl WHERE fl.film_id = f.id) DESC, f.id";

        return jdbcTemplate.query(querySql, new FilmRowMapper(), parameters.toArray()).stream()
                .map(this::enrich)
                .toList();
    }

    @Override
    public Collection<Film> getCommonFilms(Long userId, Long friendId) {
        String query = """
                SELECT f.*, m.name AS mpa_name
                FROM film f
                LEFT JOIN mpa m ON f.mpa_id = m.id
                WHERE EXISTS (SELECT 1 FROM film_like fl
                              WHERE fl.film_id = f.id AND fl.user_id = ?)
                  AND EXISTS (SELECT 1 FROM film_like fl
                              WHERE fl.film_id = f.id AND fl.user_id = ?)
                ORDER BY (SELECT COUNT(*) FROM film_like fl
                          WHERE fl.film_id = f.id) DESC, f.id
                """;

        return jdbcTemplate.query(query, new FilmRowMapper(), userId, friendId).stream()
                .map(this::enrich)
                .toList();
    }

    @Override
    public Collection<Film> getFilmsByDirector(Long directorId, String sortBy) {
        String query;
        if ("year".equals(sortBy)) {
            query = "SELECT f.*, m.name AS mpa_name FROM film f "
                    + "LEFT JOIN mpa m ON f.mpa_id = m.id "
                    + "JOIN film_director fd ON fd.film_id = f.id "
                    + "WHERE fd.director_id = ? "
                    + "ORDER BY f.release_date";
        } else {
            query = "SELECT f.*, m.name AS mpa_name FROM film f "
                    + "LEFT JOIN mpa m ON f.mpa_id = m.id "
                    + "JOIN film_director fd ON fd.film_id = f.id "
                    + "LEFT JOIN film_like fl ON fl.film_id = f.id "
                    + "WHERE fd.director_id = ? "
                    + "GROUP BY f.id, m.name "
                    + "ORDER BY COUNT(fl.user_id) DESC";
        }
        return jdbcTemplate.query(query, new FilmRowMapper(), directorId).stream()
                .map(this::enrich)
                .toList();
    }

    private void saveGenres(Long filmId, Collection<Genre> genres) {
        if (genres == null) {
            return;
        }
        for (Genre genre : genres) {
            jdbcTemplate.update("MERGE INTO film_genre(film_id, genre_id) KEY(film_id, genre_id) VALUES(?, ?)",
                    filmId, genre.getId());
        }
    }

    private void saveDirectors(Long filmId, Collection<Director> directors) {
        if (directors == null) {
            return;
        }
        for (Director director : directors) {
            jdbcTemplate.update("MERGE INTO film_director(film_id, director_id) KEY(film_id, director_id) VALUES(?, ?)",
                    filmId, director.getId());
        }
    }

    private Film enrich(Film film) {
        film.setGenres(new LinkedHashSet<>(jdbcTemplate.query(
                "SELECT g.id, g.name FROM genre g "
                        + "JOIN film_genre fg ON fg.genre_id = g.id WHERE fg.film_id = ? ORDER BY g.id",
                (rs, rowNum) -> new Genre(rs.getLong("id"), rs.getString("name")), film.getId())));
        film.setDirectors(new LinkedHashSet<>(jdbcTemplate.query(
                "SELECT d.id, d.name FROM director d "
                        + "JOIN film_director fd ON fd.director_id = d.id WHERE fd.film_id = ? ORDER BY d.id",
                (rs, rowNum) -> new Director(rs.getLong("id"), rs.getString("name")), film.getId())));
        film.setLikes(new HashSet<>(jdbcTemplate.queryForList(
                "SELECT user_id FROM film_like WHERE film_id = ?", Long.class, film.getId())));
        return film;
    }
}
