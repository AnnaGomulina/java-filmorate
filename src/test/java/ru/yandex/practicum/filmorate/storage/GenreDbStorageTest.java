package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.model.film.Genre;

import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import(GenreDbStorage.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GenreDbStorageTest {
    private final GenreDbStorage genreStorage;

    @Test
    void getAll_returnsSixGenresSortedById() {
        Collection<Genre> all = genreStorage.getAll();

        assertThat(all)
                .extracting(Genre::getId)
                .containsExactly(1L, 2L, 3L, 4L, 5L, 6L);
        assertThat(all)
                .extracting(Genre::getName)
                .containsExactly("Комедия", "Драма", "Мультфильм", "Триллер", "Документальный", "Боевик");
    }

    @Test
    void get_returnsGenreByIdOrNullForMissing() {
        assertThat(genreStorage.get(3L).getName()).isEqualTo("Мультфильм");
        assertThat(genreStorage.get(999L)).isNull();
    }
}
