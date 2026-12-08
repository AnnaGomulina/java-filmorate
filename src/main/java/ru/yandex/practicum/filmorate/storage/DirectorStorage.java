package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.film.Director;

import java.util.Collection;

public interface DirectorStorage {
    long put(Director director);

    Director update(Director director);

    boolean containsKey(Long id);

    Director get(Long id);

    Collection<Director> getAll();

    void delete(Long id);
}
