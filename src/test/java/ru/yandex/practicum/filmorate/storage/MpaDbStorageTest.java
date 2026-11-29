package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.model.film.Mpa;

import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import(MpaDbStorage.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class MpaDbStorageTest {
    private final MpaDbStorage mpaStorage;

    @Test
    void getAll_returnsFiveRatingsSortedById() {
        Collection<Mpa> all = mpaStorage.getAll();

        assertThat(all)
                .extracting(Mpa::getId)
                .containsExactly(1L, 2L, 3L, 4L, 5L);
        assertThat(all)
                .extracting(Mpa::getName)
                .containsExactly("G", "PG", "PG-13", "R", "NC-17");
    }

    @Test
    void get_returnsRatingByIdOrNullForMissing() {
        assertThat(mpaStorage.get(3L).getName()).isEqualTo("PG-13");
        assertThat(mpaStorage.get(999L)).isNull();
    }
}
