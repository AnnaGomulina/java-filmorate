package ru.yandex.practicum.filmorate.service;

import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;
import ru.yandex.practicum.filmorate.model.film.Film;

import java.util.Collection;

@Service
public interface FilmService {
    void addLike(Long filmId, Long userId);

    void removeLike(Long filmId, Long userId);

    Collection<Film> popularFilms(Long count, Long genreId, Integer year);

    Film addFilm(@RequestBody Film film);

    Film update(@RequestBody Film newFilm);

    Collection<Film> findAll();

    Film findById(Long id);

    void deleteFilm(Long id);

    Collection<Film> getFilmsByDirector(Long directorId, String sortBy);

    Collection<Film> searchFilms(String query, String by);

    Collection<Film> getCommonFilms(Long userId, Long friendId);
}
