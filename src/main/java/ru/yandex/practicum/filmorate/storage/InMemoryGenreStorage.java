package ru.yandex.practicum.filmorate.storage;

import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.model.film.Genre;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class InMemoryGenreStorage implements GenreStorage {
    private static final List<Genre> GENRES = List.of(
            new Genre(1L, "Комедия"),
            new Genre(2L, "Драма"),
            new Genre(3L, "Мультфильм"),
            new Genre(4L, "Триллер"),
            new Genre(5L, "Документальный"),
            new Genre(6L, "Боевик"));

    private final Map<Long, Genre> genreMap = GENRES.stream()
            .collect(Collectors.toMap(Genre::getId, Function.identity()));

    @Override
    public Genre get(Long id) {
        return genreMap.get(id);
    }

    @Override
    public Collection<Genre> getAll() {
        return GENRES;
    }
}
