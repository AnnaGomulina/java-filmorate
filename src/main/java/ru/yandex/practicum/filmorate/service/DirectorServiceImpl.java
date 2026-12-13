package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.ConditionsNotMetException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.film.Director;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;

import java.util.Collection;

@Slf4j
@RequiredArgsConstructor
@Service
public class DirectorServiceImpl implements DirectorService {
    @Qualifier("directorDbStorage")
    private final DirectorStorage directorStorage;

    @Override
    public Collection<Director> findAll() {
        log.info("Запрошен список всех режиссёров");
        return directorStorage.getAll();
    }

    @Override
    public Director findById(Long id) {
        Director director = directorStorage.get(id);
        if (director == null) {
            throw new NotFoundException(String.format("Режиссёр с id = %d не найден", id));
        }
        log.info("Запрошен режиссёр с id {}", id);
        return director;
    }

    @Override
    public Director addDirector(Director director) {
        validate(director);
        director.setId(directorStorage.put(director));
        log.info("Режиссёр добавлен успешно");
        return directorStorage.get(director.getId());
    }

    @Override
    public Director update(Director newDirector) {
        if (newDirector.getId() == null) {
            throw new ConditionsNotMetException("Id должен быть указан");
        }
        validate(newDirector);
        if (!directorStorage.containsKey(newDirector.getId())) {
            throw new NotFoundException(String.format("Режиссёр с id = %d не найден", newDirector.getId()));
        }
        directorStorage.update(newDirector);
        log.info("Режиссёр обновлен успешно");
        return directorStorage.get(newDirector.getId());
    }

    @Override
    public void delete(Long id) {
        if (!directorStorage.containsKey(id)) {
            throw new NotFoundException(String.format("Режиссёр с id = %d не найден", id));
        }
        directorStorage.delete(id);
        log.info("Режиссёр с id {} удален", id);
    }

    private void validate(Director director) {
        if (director.getName() == null || director.getName().isBlank()) {
            log.error("Имя режиссёра не может быть пустым");
            throw new ConditionsNotMetException("Имя режиссёра не может быть пустым");
        }
    }
}
