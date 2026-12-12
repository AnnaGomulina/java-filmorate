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
import ru.yandex.practicum.filmorate.model.film.Genre;
import ru.yandex.practicum.filmorate.model.film.Mpa;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import({FilmDbStorage.class, UserDbStorage.class, DirectorDbStorage.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class FilmDbStorageTest {
    private final FilmDbStorage filmStorage;
    private final UserDbStorage userStorage;
    private final DirectorDbStorage directorStorage;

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

    private Film filmOf(String name, int year, Long... genreIds) {
        Film film = newFilm(name);
        film.setReleaseDate(LocalDate.of(year, 1, 1));
        Set<Genre> genres = new LinkedHashSet<>();
        for (Long genreId : genreIds) {
            genres.add(new Genre(genreId, null));
        }
        film.setGenres(genres);
        return film;
    }

    private void like(long filmId, int count) {
        for (int i = 0; i < count; i++) {
            filmStorage.addLike(filmId, userStorage.put(newUser("fan" + filmId + "_" + i)));
        }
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

    @Test
    void getPopular_byGenre() {
        long comedy = filmStorage.put(filmOf("Комедия", 2000, 1L));
        filmStorage.put(filmOf("Драма", 2000, 2L));

        assertThat(filmStorage.getPopular(1L, null, 10L))
                .extracting(Film::getId)
                .containsExactly(comedy);
    }

    @Test
    void getPopular_byYear() {
        long filmOf1999 = filmStorage.put(filmOf("Фильм 1999 года", 1999));
        filmStorage.put(filmOf("Фильм 2000 года", 2000));

        assertThat(filmStorage.getPopular(null, 1999, 10L))
                .extracting(Film::getId)
                .containsExactly(filmOf1999);
    }

    @Test
    void getPopular_byGenreAndYear() {
        long match = filmStorage.put(filmOf("Комедия 1999 года", 1999, 1L));
        filmStorage.put(filmOf("Комедия 2000 года", 2000, 1L));
        filmStorage.put(filmOf("Драма 1999 года", 1999, 2L));

        assertThat(filmStorage.getPopular(1L, 1999, 10L))
                .extracting(Film::getId)
                .containsExactly(match);
    }

    @Test
    void getPopular_withoutFilters() {
        long first = filmStorage.put(filmOf("Первый", 1999, 1L));
        long second = filmStorage.put(filmOf("Второй", 2000, 2L));

        assertThat(filmStorage.getPopular(null, null, 10L))
                .extracting(Film::getId)
                .containsExactlyInAnyOrder(first, second);
    }

    @Test
    void getPopular_unknownGenre() {
        filmStorage.put(filmOf("Комедия", 2000, 1L));

        assertThat(filmStorage.getPopular(999L, null, 10L)).isEmpty();
    }

    @Test
    void getPopular_yearWithoutFilms() {
        filmStorage.put(filmOf("Фильм 2000 года", 2000));

        assertThat(filmStorage.getPopular(null, 1999, 10L)).isEmpty();
    }

    @Test
    void getPopular_sortedByLikes() {
        long twoLikes = filmStorage.put(newFilm("Два лайка"));
        long noLikes = filmStorage.put(newFilm("Без лайков"));
        long oneLike = filmStorage.put(newFilm("Один лайк"));
        like(twoLikes, 2);
        like(oneLike, 1);

        assertThat(filmStorage.getPopular(null, null, 10L))
                .extracting(Film::getId)
                .containsExactly(twoLikes, oneLike, noLikes);
    }

    @Test
    void getPopular_limit() {
        long threeLikes = filmStorage.put(newFilm("Три лайка"));
        long twoLikes = filmStorage.put(newFilm("Два лайка"));
        long oneLike = filmStorage.put(newFilm("Один лайк"));
        like(threeLikes, 3);
        like(twoLikes, 2);
        like(oneLike, 1);

        assertThat(filmStorage.getPopular(null, null, 2L))
                .extracting(Film::getId)
                .containsExactly(threeLikes, twoLikes);
    }

    @Test
    void getPopular_fillsGenres() {
        filmStorage.put(filmOf("С жанрами", 2000, 1L, 2L));

        assertThat(filmStorage.getPopular(null, null, 10L).iterator().next().getGenres())
                .extracting(Genre::getId)
                .containsExactly(1L, 2L);
    }

    @Test
    void getPopular_fillsLikes() {
        long filmId = filmStorage.put(newFilm("С лайком"));
        long userId = userStorage.put(newUser("fan"));
        filmStorage.addLike(filmId, userId);

        assertThat(filmStorage.getPopular(null, null, 10L).iterator().next().getLikes())
                .containsExactly(userId);
    }

    @Test
    void search_byTitleIgnoringCaseAndSubstring() {
        long matchingFilm = filmStorage.put(newFilm("Тёмный рыцарь"));
        filmStorage.put(newFilm("Интерстеллар"));

        assertThat(filmStorage.search("РЫЦАРЬ", Set.of("title")))
                .extracting(Film::getId)
                .containsExactly(matchingFilm);
    }

    @Test
    void search_byDirectorName() {
        Director director = new Director(null, "Кристофер Нолан");
        director.setId(directorStorage.put(director));

        Film film = newFilm("Бэтмен: Начало");
        film.setDirectors(Set.of(director));
        long matchingFilm = filmStorage.put(film);
        filmStorage.put(newFilm("Криминальное чтиво"));

        assertThat(filmStorage.search("нолан", Set.of("director")))
                .extracting(Film::getId)
                .containsExactly(matchingFilm);
    }

    @Test
    void search_byTitleOrDirectorWithoutDuplicates() {
        Director director = new Director(null, "Кристофер Нолан");
        director.setId(directorStorage.put(director));

        Film film = newFilm("Фильм Нолана");
        film.setDirectors(Set.of(director));
        long matchingFilm = filmStorage.put(film);

        assertThat(filmStorage.search("нолан", Set.of("title", "director")))
                .extracting(Film::getId)
                .containsExactly(matchingFilm);
    }

    @Test
    void search_byTitleOrDirectorFindsMatchesInEitherField() {
        Director director = new Director(null, "Кристофер Нолан");
        director.setId(directorStorage.put(director));

        long titleMatch = filmStorage.put(newFilm("Фильмы Нолана"));

        Film directorMatch = newFilm("Помни");
        directorMatch.setDirectors(Set.of(director));
        long directorMatchId = filmStorage.put(directorMatch);

        assertThat(filmStorage.search("нолан", Set.of("title", "director")))
                .extracting(Film::getId)
                .containsExactly(titleMatch, directorMatchId);
    }

    @Test
    void search_sortsByLikesDescending() {
        long lessPopular = filmStorage.put(newFilm("Бэтмен: Начало"));
        long morePopular = filmStorage.put(newFilm("Возвращение Бэтмена"));

        long user1 = userStorage.put(newUser("пользователь1"));
        long user2 = userStorage.put(newUser("пользователь2"));

        filmStorage.addLike(morePopular, user1);
        filmStorage.addLike(morePopular, user2);
        filmStorage.addLike(lessPopular, user1);

        assertThat(filmStorage.search("бэтмен", Set.of("title")))
                .extracting(Film::getId)
                .containsExactly(morePopular, lessPopular);
    }


    @Test
    void getCommonFilms_returnsIntersectionSortedByPopularity() {
        long userId = userStorage.put(newUser("commonUser"));
        long friendId = userStorage.put(newUser("commonFriend"));

        long popularFilm = filmStorage.put(newFilm("Популярный общий фильм"));
        long lessPopularFilm = filmStorage.put(newFilm("Менее популярный общий фильм"));
        long notCommonFilm = filmStorage.put(newFilm("Не общий фильм"));

        filmStorage.addLike(popularFilm, userId);
        filmStorage.addLike(popularFilm, friendId);
        like(popularFilm, 2);

        filmStorage.addLike(lessPopularFilm, userId);
        filmStorage.addLike(lessPopularFilm, friendId);

        filmStorage.addLike(notCommonFilm, userId);

        assertThat(filmStorage.getCommonFilms(userId, friendId))
                .extracting(Film::getId)
                .containsExactly(popularFilm, lessPopularFilm);
    }
}
