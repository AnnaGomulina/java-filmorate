package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.film.Mpa;

import java.util.Collection;

public interface MpaStorage {
    Mpa get(Long id);

    Collection<Mpa> getAll();
}
