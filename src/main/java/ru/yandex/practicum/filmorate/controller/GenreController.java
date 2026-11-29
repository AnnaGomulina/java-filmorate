package ru.yandex.practicum.filmorate.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.film.Genre;
import ru.yandex.practicum.filmorate.storage.GenreStorage;

import java.util.Collection;

@Slf4j
@RestController
@RequestMapping("/genres")
@RequiredArgsConstructor
public class GenreController {
    @Qualifier("genreDbStorage")
    private final GenreStorage genreStorage;

    @GetMapping
    public Collection<Genre> findAll() {
        log.info("Запрошен список всех жанров");
        return genreStorage.getAll();
    }

    @GetMapping("/{id}")
    public Genre getGenre(@PathVariable Long id) {
        Genre genre = genreStorage.get(id);
        if (genre == null) {
            throw new NotFoundException(String.format("Жанр с id = %d не найден", id));
        }
        log.info("Запрошен жанр с id {}", id);
        return genre;
    }
}
