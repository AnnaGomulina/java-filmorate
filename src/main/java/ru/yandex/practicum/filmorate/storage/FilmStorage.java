package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.film.Film;

import java.util.Collection;

public interface FilmStorage {
    long put(Film film);

    Film update(Film film);

    boolean containsKey(Long id);

    Film get(Long id);

    Collection<Film> getAll();

    Collection<Film> getPopular(Long genreId, Integer year, Long count);

    void addLike(Long filmId, Long userId);

    void removeLike(Long filmId, Long userId);

    void delete(Long id);
  
    Collection<Film> getFilmsByDirector(Long directorId, String sortBy);
}
