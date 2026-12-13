package ru.yandex.practicum.filmorate.service;

import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.model.film.Director;

import java.util.Collection;

@Service
public interface DirectorService {
    Collection<Director> findAll();

    Director findById(Long id);

    Director addDirector(Director director);

    Director update(Director newDirector);

    void delete(Long id);
}
