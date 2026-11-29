package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.model.film.Genre;
import ru.yandex.practicum.filmorate.model.film.Mpa;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import({FilmDbStorage.class, UserDbStorage.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class FilmDbStorageTest {
    private final FilmDbStorage filmStorage;
    private final UserDbStorage userStorage;

    private Film newFilm(String name) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("Описание");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(120L);
        film.setMpa(new Mpa(1L, "G"));
        return film;
    }

    private User newUser(String login) {
        User user = new User();
        user.setEmail(login + "@mail.ru");
        user.setLogin(login);
        user.setName("Имя " + login);
        user.setBirthday(LocalDate.of(1990, 1, 1));
        return user;
    }

    @Test
    void put_savesFilmWithMpaAndGenres() {
        Film film = newFilm("Фильм с жанрами");
        film.setGenres(Set.of(new Genre(1L, "Комедия"), new Genre(2L, "Драма")));

        long id = filmStorage.put(film);

        assertThat(id).isPositive();
        Film saved = filmStorage.get(id);
        assertThat(saved.getName()).isEqualTo("Фильм с жанрами");
        assertThat(saved.getDescription()).isEqualTo("Описание");
        assertThat(saved.getReleaseDate()).isEqualTo(LocalDate.of(2000, 1, 1));
        assertThat(saved.getDuration()).isEqualTo(120L);
        assertThat(saved.getMpa().getName()).isEqualTo("G");
        assertThat(saved.getGenres())
                .extracting(Genre::getId)
                .containsExactly(1L, 2L);
        assertThat(saved.getLikes()).isEmpty();
    }

    @Test
    void put_savesFilmWithoutMpaAndGenres() {
        Film film = newFilm("Фильм без справочников");
        film.setMpa(null);
        film.setGenres(null);

        long id = filmStorage.put(film);

        Film saved = filmStorage.get(id);
        assertThat(saved.getMpa()).isNull();
        assertThat(saved.getGenres()).isEmpty();
    }

    @Test
    void update_replacesFieldsAndGenres() {
        Film film = newFilm("Старое название");
        film.setGenres(Set.of(new Genre(1L, "Комедия")));
        long id = filmStorage.put(film);

        Film updated = newFilm("Новое название");
        updated.setId(id);
        updated.setDescription("Новое описание");
        updated.setDuration(90L);
        updated.setGenres(Set.of(new Genre(2L, "Драма")));
        filmStorage.update(updated);

        Film saved = filmStorage.get(id);
        assertThat(saved.getName()).isEqualTo("Новое название");
        assertThat(saved.getDescription()).isEqualTo("Новое описание");
        assertThat(saved.getDuration()).isEqualTo(90L);
        assertThat(saved.getGenres())
                .extracting(Genre::getId)
                .containsExactly(2L);
    }

    @Test
    void update_preservesLikes() {
        long userId = userStorage.put(newUser("fan"));
        long filmId = filmStorage.put(newFilm("Лайкнутый фильм"));
        filmStorage.addLike(filmId, userId);

        Film updated = newFilm("Обновлённый фильм");
        updated.setId(filmId);
        filmStorage.update(updated);

        assertThat(filmStorage.get(filmId).getLikes()).containsExactly(userId);
    }

    @Test
    void containsKey_trueForExistingAndFalseForMissing() {
        long id = filmStorage.put(newFilm("Существующий"));

        assertThat(filmStorage.containsKey(id)).isTrue();
        assertThat(filmStorage.containsKey(9999L)).isFalse();
    }

    @Test
    void getAll_returnsAllSavedFilms() {
        long id1 = filmStorage.put(newFilm("Первый"));
        long id2 = filmStorage.put(newFilm("Второй"));

        assertThat(filmStorage.getAll())
                .extracting(Film::getId)
                .contains(id1, id2);
    }

    @Test
    void addLikeIsIdempotentAndRemoveLikeDeletes() {
        long userId = userStorage.put(newUser("liker"));
        long filmId = filmStorage.put(newFilm("Фильм для лайка"));

        filmStorage.addLike(filmId, userId);
        filmStorage.addLike(filmId, userId);
        assertThat(filmStorage.get(filmId).getLikes()).containsExactly(userId);

        filmStorage.removeLike(filmId, userId);
        assertThat(filmStorage.get(filmId).getLikes()).isEmpty();
    }
}
