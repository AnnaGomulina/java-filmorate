package ru.yandex.practicum.filmorate.storage;

import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.model.film.Director;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Component
public class InMemoryDirectorStorage implements DirectorStorage {
    private final Map<Long, Director> directors = new HashMap<>();

    @Override
    public long put(Director director) {
        long id = directors.keySet()
                .stream()
                .mapToLong(i -> i)
                .max()
                .orElse(0) + 1;
        director.setId(id);
        directors.put(id, director);
        return id;
    }

    @Override
    public Director update(Director director) {
        directors.put(director.getId(), director);
        return director;
    }

    @Override
    public boolean containsKey(Long id) {
        return directors.containsKey(id);
    }

    @Override
    public Director get(Long id) {
        return directors.get(id);
    }

    @Override
    public Collection<Director> getAll() {
        return directors.values();
    }

    @Override
    public void delete(Long id) {
        directors.remove(id);
    }
}
