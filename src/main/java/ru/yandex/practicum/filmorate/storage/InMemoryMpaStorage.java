package ru.yandex.practicum.filmorate.storage;

import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.model.film.Mpa;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class InMemoryMpaStorage implements MpaStorage {
    private static final List<Mpa> MPA_LIST = List.of(
            new Mpa(1L, "G"),
            new Mpa(2L, "PG"),
            new Mpa(3L, "PG-13"),
            new Mpa(4L, "R"),
            new Mpa(5L, "NC-17"));

    private final Map<Long, Mpa> mpaMap = MPA_LIST.stream()
            .collect(Collectors.toMap(Mpa::getId, Function.identity()));

    @Override
    public Mpa get(Long id) {
        return mpaMap.get(id);
    }

    @Override
    public Collection<Mpa> getAll() {
        return MPA_LIST;
    }
}
