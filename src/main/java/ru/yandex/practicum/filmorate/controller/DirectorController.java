package ru.yandex.practicum.filmorate.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.model.film.Director;
import ru.yandex.practicum.filmorate.service.DirectorService;

import java.util.Collection;

@Slf4j
@RestController
@RequestMapping("/directors")
@RequiredArgsConstructor
public class DirectorController {
    private static final String ID_PATH = "/{id}";

    private final DirectorService directorService;

    @GetMapping
    public Collection<Director> findAll() {
        return directorService.findAll();
    }

    @GetMapping(ID_PATH)
    public Director getDirector(@PathVariable Long id) {
        return directorService.findById(id);
    }

    @PostMapping
    public Director addDirector(@RequestBody Director director) {
        return directorService.addDirector(director);
    }

    @PutMapping
    public Director update(@RequestBody Director newDirector) {
        return directorService.update(newDirector);
    }

    @DeleteMapping(ID_PATH)
    public void delete(@PathVariable Long id) {
        directorService.delete(id);
    }
}
