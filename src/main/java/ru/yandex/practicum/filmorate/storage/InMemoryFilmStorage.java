package ru.yandex.practicum.filmorate.storage;

import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.model.film.Film;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class InMemoryFilmStorage implements FilmStorage {
    private final Map<Long, Film> films = new HashMap<>();

    @Override
    public long put(Film film) {
        long id = films.keySet()
                .stream()
                .mapToLong(i -> i)
                .max()
                .orElse(0) + 1;
        film.setId(id);
        films.put(id, film);
        return id;
    }

    @Override
    public Film update(Film film) {
        films.put(film.getId(), film);
        return film;
    }

    @Override
    public boolean containsKey(Long id) {
        return films.containsKey(id);
    }

    @Override
    public Film get(Long id) {
        return films.get(id);
    }

    @Override
    public Collection<Film> getAll() {
        return films.values();
    }

    @Override
    public Collection<Film> getPopular(Long genreId, Integer year, Long count) {
        throw new UnsupportedOperationException("getPopular не поддерживается в InMemoryFilmStorage");
    }

    @Override
    public void addLike(Long filmId, Long userId) {
        Film film = films.get(filmId);
        if (film != null) {
            film.getLikes().add(userId);
        }
    }

    @Override
    public void removeLike(Long filmId, Long userId) {
        Film film = films.get(filmId);
        if (film != null) {
            film.getLikes().remove(userId);
        }
    }

    @Override
    public void delete(Long id) {
        films.remove(id);
    }

    @Override
    public Collection<Film> search(String query, Set<String> by) {
        String searchQuery = query.toLowerCase(Locale.ROOT);
        Comparator<Film> popularityComparator = Comparator
                .comparing((Film film) -> film.getLikes().size())
                .reversed()
                .thenComparing(Film::getId);

        return films.values().stream()
                .filter(film -> (by.contains("title")
                        && film.getName().toLowerCase(Locale.ROOT).contains(searchQuery))
                        || (by.contains("director") && film.getDirectors() != null
                        && film.getDirectors().stream().anyMatch(director ->
                        director.getName().toLowerCase(Locale.ROOT).contains(searchQuery))))
                .sorted(popularityComparator)
                .toList();
    }

    @Override
    public Collection<Film> getCommonFilms(Long userId, Long friendId) {
        Comparator<Film> popularityComparator = Comparator
                .comparing((Film film) -> film.getLikes().size())
                .reversed()
                .thenComparing(Film::getId);

        return films.values().stream()
                .filter(film -> film.getLikes().contains(userId) && film.getLikes().contains(friendId))
                .sorted(popularityComparator)
                .toList();
    }

    @Override
    public Collection<Film> getFilmsByDirector(Long directorId, String sortBy) {
        Comparator<Film> comparator = "year".equals(sortBy)
                ? Comparator.comparing(Film::getReleaseDate).thenComparing(Film::getId)
                : Comparator.comparing((Film film) -> film.getLikes().size()).reversed().thenComparing(Film::getId);
        return films.values().stream()
                .filter(film -> film.getDirectors() != null && film.getDirectors().stream()
                        .anyMatch(director -> director.getId().equals(directorId)))
                .sorted(comparator)
                .toList();
    }
}
