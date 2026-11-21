package ru.yandex.practicum.filmorate.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.film.Mpa;
import ru.yandex.practicum.filmorate.storage.MpaStorage;

import java.util.Collection;

@Slf4j
@RestController
@RequestMapping("/mpa")
@RequiredArgsConstructor
public class MpaController {
    @Qualifier("mpaDbStorage")
    private final MpaStorage mpaStorage;

    @GetMapping
    public Collection<Mpa> findAll() {
        log.info("Запрошен список всех рейтингов");
        return mpaStorage.getAll();
    }

    @GetMapping("/{id}")
    public Mpa getMpa(@PathVariable Long id) {
        Mpa mpa = mpaStorage.get(id);
        if (mpa == null) {
            throw new NotFoundException(String.format("Рейтинг с id = %d не найден", id));
        }
        log.info("Запрошен рейтинг с id {}", id);
        return mpa;
    }
}
