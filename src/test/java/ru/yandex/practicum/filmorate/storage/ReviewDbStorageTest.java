package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.model.film.Film;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@JdbcTest
@AutoConfigureTestDatabase
@Import({ReviewDbStorage.class, UserDbStorage.class, FilmDbStorage.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ReviewDbStorageTest {
    private final ReviewDbStorage reviewStorage;
    private final UserDbStorage userStorage;
    private final FilmDbStorage filmStorage;
    private final JdbcTemplate jdbcTemplate;

    private User newUser(String login) {
        User user = new User();
        user.setEmail(login + "@mail.ru");
        user.setLogin(login);
        user.setName("Имя " + login);
        user.setBirthday(LocalDate.of(1990, 1, 1));
        return user;
    }

    private Film newFilm(String name) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("Описание");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(120L);
        return film;
    }

    private Review newReview(String content, Boolean isPositive, long userId, long filmId) {
        Review review = new Review();
        review.setContent(content);
        review.setIsPositive(isPositive);
        review.setUserId(userId);
        review.setFilmId(filmId);
        return review;
    }

    private void setUseful(long reviewId, long useful) {
        jdbcTemplate.update("UPDATE reviews SET useful = ? WHERE review_id = ?", useful, reviewId);
    }

    private List<Boolean> reactionTypes(long reviewId) {
        return jdbcTemplate.queryForList(
                "SELECT is_positive FROM review_like WHERE review_id = ? ORDER BY user_id",
                Boolean.class, reviewId);
    }

    @Test
    void put_savesReview() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));

        long id = reviewStorage.put(newReview("Отличный фильм", true, userId, filmId));

        Review saved = reviewStorage.get(id);
        assertThat(saved.getContent()).isEqualTo("Отличный фильм");
        assertThat(saved.getIsPositive()).isTrue();
        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getFilmId()).isEqualTo(filmId);
        assertThat(saved.getUseful()).isEqualTo(0L);
    }

    @Test
    void put_ignoresUseful() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        Review rated = newReview("С рейтингом", false, userId, filmId);
        rated.setUseful(999L);

        long ratedId = reviewStorage.put(rated);
        long plainId = reviewStorage.put(newReview("Без рейтинга", true, userId, filmId));

        assertThat(reviewStorage.get(ratedId).getUseful()).isEqualTo(0L);
        assertThat(reviewStorage.get(plainId).getUseful()).isEqualTo(0L);
    }

    @Test
    void containsKey_trueForExistingAndFalseForMissing() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        assertThat(reviewStorage.containsKey(id)).isTrue();
        assertThat(reviewStorage.containsKey(9999L)).isFalse();
    }

    @Test
    void update_changesContentAndType() {
        long userId = userStorage.put(newUser("anna"));
        long otherUserId = userStorage.put(newUser("boris"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long otherFilmId = filmStorage.put(newFilm("Другой фильм"));
        long id = reviewStorage.put(newReview("Старый текст", true, userId, filmId));
        setUseful(id, 5);

        Review changes = newReview("Новый текст", false, otherUserId, otherFilmId);
        changes.setReviewId(id);
        changes.setUseful(-50L);
        Review updated = reviewStorage.update(changes);

        assertThat(updated.getContent()).isEqualTo("Новый текст");
        assertThat(updated.getIsPositive()).isFalse();
        assertThat(updated.getUserId()).isEqualTo(userId);
        assertThat(updated.getFilmId()).isEqualTo(filmId);
        assertThat(updated.getUseful()).isEqualTo(5L);
    }

    @Test
    void getAll_sortedByUseful() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long first = reviewStorage.put(newReview("Первый", true, userId, filmId));
        long second = reviewStorage.put(newReview("Второй", true, userId, filmId));
        long third = reviewStorage.put(newReview("Третий", false, userId, filmId));
        long fourth = reviewStorage.put(newReview("Четвёртый", true, userId, filmId));
        setUseful(first, 5);
        setUseful(third, 2);
        setUseful(fourth, 5);

        assertThat(reviewStorage.getAll(null, 10L))
                .extracting(Review::getReviewId)
                .containsExactly(first, fourth, third, second);
    }

    @Test
    void getAll_filtersByFilmId() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long otherFilmId = filmStorage.put(newFilm("Другой фильм"));
        long first = reviewStorage.put(newReview("К первому", true, userId, filmId));
        long second = reviewStorage.put(newReview("Ко второму", false, userId, otherFilmId));
        long third = reviewStorage.put(newReview("Снова к первому", true, userId, filmId));

        assertThat(reviewStorage.getAll(filmId, 10L))
                .extracting(Review::getReviewId)
                .containsExactly(first, third);
        assertThat(reviewStorage.getAll(otherFilmId, 10L))
                .extracting(Review::getReviewId)
                .containsExactly(second);
        assertThat(reviewStorage.getAll(9999L, 10L)).isEmpty();
    }

    @Test
    void getAll_limitAndDefault() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        for (int i = 1; i <= 12; i++) {
            reviewStorage.put(newReview("Отзыв " + i, true, userId, filmId));
        }

        assertThat(reviewStorage.getAll(null, null)).hasSize(10);
        assertThat(reviewStorage.getAll(filmId, null)).hasSize(10);
        assertThat(reviewStorage.getAll(null, 3L)).hasSize(3);
        assertThat(reviewStorage.getAll(null, 20L)).hasSize(12);
    }

    @Test
    void delete_removesWithReactions() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));
        setUseful(id, 3);
        jdbcTemplate.update("INSERT INTO review_like(review_id, user_id, is_positive) VALUES(?, ?, ?)",
                id, userId, true);
        Review toDelete = newReview("Другой текст", false, userId, filmId);
        toDelete.setReviewId(id);

        Review deleted = reviewStorage.delete(toDelete);

        assertThat(deleted.getContent()).isEqualTo("Отзыв");
        assertThat(deleted.getUseful()).isEqualTo(3L);
        assertThat(reviewStorage.containsKey(id)).isFalse();
        Integer reactions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM review_like WHERE review_id = ?", Integer.class, id);
        assertThat(reactions).isEqualTo(0);
    }

    @Test
    void get_throwsWhenMissing() {
        assertThatThrownBy(() -> reviewStorage.get(9999L))
                .isInstanceOf(EmptyResultDataAccessException.class);
    }

    @Test
    void addReaction_newLike() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.addReaction(id, userId, true);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(1L);
        assertThat(reactionTypes(id)).containsExactly(true);
    }

    @Test
    void addReaction_newDislike() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.addReaction(id, userId, false);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(-1L);
        assertThat(reactionTypes(id)).containsExactly(false);
    }

    @Test
    void addReaction_repeatLike() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.addReaction(id, userId, true);
        reviewStorage.addReaction(id, userId, true);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(1L);
        assertThat(reactionTypes(id)).containsExactly(true);
    }

    @Test
    void addReaction_switchToDislike() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.addReaction(id, userId, true);
        reviewStorage.addReaction(id, userId, false);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(-1L);
        assertThat(reactionTypes(id)).containsExactly(false);
    }

    @Test
    void addReaction_countsEachUser() {
        long userId = userStorage.put(newUser("anna"));
        long otherUserId = userStorage.put(newUser("boris"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.addReaction(id, userId, true);
        reviewStorage.addReaction(id, otherUserId, false);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(0L);
        assertThat(reactionTypes(id)).containsExactly(true, false);
    }

    @Test
    void removeReaction_like() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.addReaction(id, userId, true);

        reviewStorage.removeReaction(id, userId, true);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(0L);
        assertThat(reactionTypes(id)).isEmpty();
    }

    @Test
    void removeReaction_dislike() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.addReaction(id, userId, false);

        reviewStorage.removeReaction(id, userId, false);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(0L);
        assertThat(reactionTypes(id)).isEmpty();
    }

    @Test
    void removeReaction_otherType() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.addReaction(id, userId, false);

        reviewStorage.removeReaction(id, userId, true);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(-1L);
        assertThat(reactionTypes(id)).containsExactly(false);
    }

    @Test
    void removeReaction_whenMissing() {
        long userId = userStorage.put(newUser("anna"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long id = reviewStorage.put(newReview("Отзыв", true, userId, filmId));

        reviewStorage.removeReaction(id, userId, true);

        assertThat(reviewStorage.get(id).getUseful()).isEqualTo(0L);
        assertThat(reactionTypes(id)).isEmpty();
    }

    @Test
    void getAll_sortedByReactions() {
        long userId = userStorage.put(newUser("anna"));
        long otherUserId = userStorage.put(newUser("boris"));
        long filmId = filmStorage.put(newFilm("Фильм"));
        long liked = reviewStorage.put(newReview("Понравился", true, userId, filmId));
        long disliked = reviewStorage.put(newReview("Не понравился", false, otherUserId, filmId));
        long unrated = reviewStorage.put(newReview("Без оценок", true, userId, filmId));

        reviewStorage.addReaction(liked, userId, true);
        reviewStorage.addReaction(disliked, otherUserId, false);

        assertThat(reviewStorage.getAll(null, 10L))
                .extracting(Review::getReviewId)
                .containsExactly(liked, unrated, disliked);
    }
}
