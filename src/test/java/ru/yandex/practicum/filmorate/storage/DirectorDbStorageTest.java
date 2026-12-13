package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.model.film.Director;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.model.film.Mpa;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import({DirectorDbStorage.class, FilmDbStorage.class, UserDbStorage.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DirectorDbStorageTest {
    private final DirectorDbStorage directorStorage;
    private final FilmDbStorage filmStorage;
    private final UserDbStorage userStorage;

    private Film newFilm(String name, LocalDate releaseDate) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("Описание");
        film.setReleaseDate(releaseDate);
        film.setDuration(120L);
        film.setMpa(new Mpa(1L, "G"));
        return film;
    }

    @Test
    void crudAndCascadeDeleteFromFilms() {
        long id = directorStorage.put(new Director(null, "Гайдай"));
        assertThat(directorStorage.containsKey(id)).isTrue();
        assertThat(directorStorage.get(id).getName()).isEqualTo("Гайдай");

        directorStorage.update(new Director(id, "Леонид Гайдай"));
        assertThat(directorStorage.get(id).getName()).isEqualTo("Леонид Гайдай");
        assertThat(directorStorage.getAll()).extracting(Director::getId).contains(id);

        Film film = newFilm("Операция Ы", LocalDate.of(1965, 7, 23));
        film.setDirectors(Set.of(new Director(id, "Леонид Гайдай")));
        long filmId = filmStorage.put(film);

        assertThat(filmStorage.get(filmId).getDirectors()).hasSize(1);

        directorStorage.delete(id);

        assertThat(directorStorage.get(id)).isNull();
        assertThat(filmStorage.get(filmId).getDirectors()).isEmpty();
    }

    @Test
    void getFilmsByDirector_sortedByYearAndLikesAndClearOnUpdate() {
        long directorId = directorStorage.put(new Director(null, "Тарковский"));

        Film film1 = newFilm("Сталкер", LocalDate.of(1979, 5, 25));
        film1.setDirectors(Set.of(new Director(directorId, "Тарковский")));
        long film1Id = filmStorage.put(film1);

        Film film2 = newFilm("Солярис", LocalDate.of(1972, 3, 20));
        film2.setDirectors(Set.of(new Director(directorId, "Тарковский")));
        long film2Id = filmStorage.put(film2);

        User user = new User(null, "cinephile@mail.ru", "cinephile", "Имя", LocalDate.of(1990, 1, 1));
        long userId = userStorage.put(user);
        filmStorage.addLike(film1Id, userId);

        assertThat(filmStorage.getFilmsByDirector(directorId, "year"))
                .extracting(Film::getId)
                .containsExactly(film2Id, film1Id);

        assertThat(filmStorage.getFilmsByDirector(directorId, "likes"))
                .extracting(Film::getId)
                .containsExactly(film1Id, film2Id);

        Film cleared = newFilm("Сталкер", LocalDate.of(1979, 5, 25));
        cleared.setId(film1Id);
        cleared.setDirectors(Set.of());
        filmStorage.update(cleared);

        assertThat(filmStorage.get(film1Id).getDirectors()).isEmpty();
    }
}
