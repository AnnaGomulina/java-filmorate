package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.model.film.Genre;
import ru.yandex.practicum.filmorate.model.film.Mpa;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import({FilmDbStorage.class, UserDbStorage.class, ReviewDbStorage.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DeleteEndpointDbStorageTest {
    private final FilmDbStorage filmStorage;
    private final UserDbStorage userStorage;
    private final ReviewDbStorage reviewStorage;

    @Test
    void deleteFilmAndDeleteUserCascadeCleanly() {
        User u1 = new User(null, "u1@mail.ru", "u1", "User 1", LocalDate.of(1990, 1, 1));
        User u2 = new User(null, "u2@mail.ru", "u2", "User 2", LocalDate.of(1992, 2, 2));
        long u1Id = userStorage.put(u1);
        long u2Id = userStorage.put(u2);
        userStorage.addFriend(u2Id, u1Id);

        Film film = new Film();
        film.setName("Film");
        film.setDescription("Desc");
        film.setReleaseDate(LocalDate.of(2005, 5, 5));
        film.setDuration(100L);
        film.setMpa(new Mpa(1L, "G"));
        film.setGenres(Set.of(new Genre(1L, "Комедия")));
        long filmId = filmStorage.put(film);
        filmStorage.addLike(filmId, u1Id);

        Review review = new Review();
        review.setContent("Great film");
        review.setIsPositive(true);
        review.setUserId(u2Id);
        review.setFilmId(filmId);
        long reviewId = reviewStorage.put(review);
        reviewStorage.addReaction(reviewId, u1Id, true);
        assertThat(reviewStorage.get(reviewId).getUseful()).isEqualTo(1L);

        userStorage.delete(u1Id);
        assertThat(userStorage.containsKey(u1Id)).isFalse();
        assertThat(userStorage.getFriends(u2Id)).isEmpty();
        assertThat(filmStorage.get(filmId).getLikes()).isEmpty();
        assertThat(reviewStorage.get(reviewId).getUseful()).isEqualTo(0L);

        filmStorage.delete(filmId);
        assertThat(filmStorage.containsKey(filmId)).isFalse();
    }
}
