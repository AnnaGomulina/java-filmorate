package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.film.Genre;

import java.util.Collection;

public interface GenreStorage {
    Genre get(Long id);

    Collection<Genre> getAll();
}
