
package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.ConditionsNotMetException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.Operation;
import ru.yandex.practicum.filmorate.model.film.Director;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.model.film.Genre;
import ru.yandex.practicum.filmorate.model.film.Mpa;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.GenreStorage;
import ru.yandex.practicum.filmorate.storage.MpaStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class FilmServiceImpl implements FilmService {

    @Qualifier("filmDbStorage")
    private final FilmStorage filmStorage;

    @Qualifier("userDbStorage")
    private final UserStorage userStorage;

    @Qualifier("mpaDbStorage")
    private final MpaStorage mpaStorage;

    @Qualifier("genreDbStorage")
    private final GenreStorage genreStorage;

    @Qualifier("directorDbStorage")
    private final DirectorStorage directorStorage;

    @Qualifier("eventDbStorage")
    private final EventStorage eventStorage;

    @Override
    public void addLike(Long filmId, Long userId) {
        checkFilmExists(filmId);
        checkUserExists(userId);

        Film film = filmStorage.get(filmId);

        if (!film.getLikes().contains(userId)) {
            filmStorage.addLike(filmId, userId);
        }

        Event event = new Event(
                null,
                System.currentTimeMillis(),
                userId,
                EventType.LIKE,
                Operation.ADD,
                filmId
        );

        eventStorage.addEvent(event);

        log.info("Пользователь с id {} лайкнул фильм с id {}", userId, filmId);
    }

    @Override
    public void removeLike(Long filmId, Long userId) {
        checkFilmExists(filmId);
        checkUserExists(userId);

        Film film = filmStorage.get(filmId);

        if (film.getLikes().contains(userId)) {
            filmStorage.removeLike(filmId, userId);

            Event event = new Event(
                    null,
                    System.currentTimeMillis(),
                    userId,
                    EventType.LIKE,
                    Operation.REMOVE,
                    filmId
            );

            eventStorage.addEvent(event);
        }

        log.info("Пользователь с id {} удалил лайк у фильма с id {}", userId, filmId);
    }

    @Override
    public Collection<Film> popularFilms(Long count, Long genreId, Integer year) {
        if (count < 0) {
            log.error("Количество фильмов не может быть отрицательным");
            throw new ConditionsNotMetException("Количество фильмов не может быть отрицательным");
        }

        log.info("Популярные фильмы: количество {}, жанр {}, год {}", count, genreId, year);
        return filmStorage.getPopular(genreId, year, count);
    }

    @Override
    public Film addFilm(Film film) {
        validate(film);
        checkMpaAndGenres(film);
        checkDirectors(film);

        film.setId(filmStorage.put(film));

        log.info("Фильм добавлен успешно");
        return filmStorage.get(film.getId());
    }

    @Override
    public Film update(Film newFilm) {
        validate(newFilm);

        if (!filmStorage.containsKey(newFilm.getId())) {
            throw new NotFoundException(
                    String.format("Фильм с id = %d не найден", newFilm.getId())
            );
        }

        checkMpaAndGenres(newFilm);
        checkDirectors(newFilm);

        filmStorage.update(newFilm);

        log.info("Фильм обновлен успешно");
        return filmStorage.get(newFilm.getId());
    }

    @Override
    public Collection<Film> findAll() {
        return filmStorage.getAll();
    }

    @Override
    public Film findById(Long id) {
        checkFilmExists(id);
        return filmStorage.get(id);
    }

    @Override
    public void deleteFilm(Long id) {
        checkFilmExists(id);
        log.info("Фильм с id {} удален", id);
        filmStorage.delete(id);
    }

    @Override
    public Collection<Film> searchFilms(String query, String by) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        Set<String> searchFields = Arrays.stream(by == null ? new String[0] : by.split(","))
                .map(String::trim)
                .map(value -> value.toLowerCase(Locale.ROOT))
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toSet());

        if (searchFields.isEmpty() || !Set.of("title", "director").containsAll(searchFields)) {
            throw new ConditionsNotMetException(
                    "Параметр by должен содержать title, director или оба значения"
            );
        }

        return filmStorage.search(query.trim(), searchFields);
    }

    @Override
    public Collection<Film> getCommonFilms(Long userId, Long friendId) {
        checkUserExists(userId);
        checkUserExists(friendId);

        log.info("Запрошены общие фильмы пользователей с id {} и {}", userId, friendId);
        return filmStorage.getCommonFilms(userId, friendId);
    }

    @Override
    public Collection<Film> getFilmsByDirector(Long directorId, String sortBy) {
        if (!directorStorage.containsKey(directorId)) {
            throw new NotFoundException(
                    String.format("Режиссер с id = %d не найден", directorId)
            );
        }

        if (!"year".equals(sortBy) && !"likes".equals(sortBy)) {
            throw new ConditionsNotMetException(
                    "Некорректный параметр сортировки: " + sortBy
            );
        }

        log.info(
                "Запрошены фильмы режиссера с id {} с сортировкой {}",
                directorId,
                sortBy
        );

        return filmStorage.getFilmsByDirector(directorId, sortBy);
    }

    private void validate(Film film) {
        if (film.getName() == null || film.getName().isBlank()) {
            log.error("Название не может быть пустым");
            throw new ConditionsNotMetException("Название не может быть пустым");
        }

        if (film.getDescription().length() > 200) {
            log.error("Максимальная длина описания — 200 символов");
            throw new ConditionsNotMetException(
                    "Максимальная длина описания — 200 символов"
            );
        }

        if (film.getReleaseDate().isBefore(LocalDate.of(1895, 12, 28))) {
            log.error("Дата релиза — не раньше 28 декабря 1895 года");
            throw new ConditionsNotMetException(
                    "Дата релиза — не раньше 28 декабря 1895 года"
            );
        }

        if (film.getDuration() < 0) {
            log.error("Продолжительность фильма должна быть положительным числом");
            throw new ConditionsNotMetException(
                    "Продолжительность фильма должна быть положительным числом"
            );
        }
    }

    private void checkMpaAndGenres(Film film) {
        if (film.getMpa() != null) {
            Mpa mpa = mpaStorage.get(film.getMpa().getId());

            if (mpa == null) {
                throw new NotFoundException(
                        String.format("Рейтинг с id = %d не найден", film.getMpa().getId())
                );
            }

            film.setMpa(mpa);
        }

        if (film.getGenres() != null) {
            LinkedHashSet<Genre> validated = new LinkedHashSet<>();

            for (Genre genre : film.getGenres()) {
                Genre found = genreStorage.get(genre.getId());

                if (found == null) {
                    throw new NotFoundException(
                            String.format("Жанр с id = %d не найден", genre.getId())
                    );
                }

                validated.add(found);
            }

            film.setGenres(validated);
        }
    }

    private void checkDirectors(Film film) {
        if (film.getDirectors() != null) {
            LinkedHashSet<Director> validated = new LinkedHashSet<>();

            for (Director director : film.getDirectors()) {
                Director found = directorStorage.get(director.getId());

                if (found == null) {
                    throw new NotFoundException(
                            String.format("Режиссер с id = %d не найден", director.getId())
                    );
                }

                validated.add(found);
            }

            film.setDirectors(validated);
        } else {
            film.setDirectors(new LinkedHashSet<>());
        }
    }

    private void checkFilmExists(Long id) {
        if (!filmStorage.containsKey(id)) {
            throw new NotFoundException(
                    String.format("Фильм с id = %d не найден", id)
            );
        }
    }

    private void checkUserExists(Long id) {
        if (!userStorage.containsKey(id)) {
            throw new NotFoundException(
                    String.format("Пользователь с id = %d не найден", id)
            );
        }
    }
}
