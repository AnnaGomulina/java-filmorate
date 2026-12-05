package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.ConditionsNotMetException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.Operation;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.ReviewStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.util.Collection;

@Slf4j
@RequiredArgsConstructor
@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewStorage reviewStorage;

    @Qualifier("filmDbStorage")
    private final FilmStorage filmStorage;

    @Qualifier("userDbStorage")
    private final UserStorage userStorage;

    @Qualifier("eventDbStorage")
    private final EventStorage eventStorage;

    @Override
    public Review addReview(Review review) {
        validate(review);

        if (review.getUserId() == null) {
            log.error("Должен быть указан пользователь");
            throw new ConditionsNotMetException("Должен быть указан пользователь");
        }

        if (review.getFilmId() == null) {
            log.error("Должен быть указан фильм");
            throw new ConditionsNotMetException("Должен быть указан фильм");
        }

        checkUserExists(review.getUserId());
        checkFilmExists(review.getFilmId());

        review.setReviewId(reviewStorage.put(review));

        addReviewEvent(review, Operation.ADD);

        log.info("Отзыв добавлен успешно");

        return reviewStorage.get(review.getReviewId());
    }

    @Override
    public Review update(Review review) {
        validate(review);

        if (review.getReviewId() == null) {
            log.error("Должен быть указан идентификатор отзыва");
            throw new ConditionsNotMetException("Должен быть указан идентификатор отзыва");
        }

        checkReviewExists(review.getReviewId());

        Review updatedReview = reviewStorage.update(review);

        addReviewEvent(updatedReview, Operation.UPDATE);

        log.info("Отзыв обновлен успешно");

        return updatedReview;
    }

    @Override
    public void delete(Long id) {
        checkReviewExists(id);

        Review deletedReview = reviewStorage.get(id);

        reviewStorage.delete(deletedReview);

        addReviewEvent(deletedReview, Operation.REMOVE);

        log.info("Отзыв с id {} удален", id);
    }

    @Override
    public Review findById(Long id) {
        checkReviewExists(id);
        return reviewStorage.get(id);
    }

    @Override
    public Collection<Review> findAll(Long filmId, Long count) {
        if (count != null && count < 0) {
            log.error("Количество отзывов не может быть отрицательным");
            throw new ConditionsNotMetException("Количество отзывов не может быть отрицательным");
        }

        if (filmId != null) {
            checkFilmExists(filmId);
        }

        return reviewStorage.getAll(filmId, count);
    }

    @Override
    public void addLike(Long reviewId, Long userId) {
        checkReviewExists(reviewId);
        checkUserExists(userId);

        log.info("Пользователь с id {} поставил лайк отзыву с id {}", userId, reviewId);

        reviewStorage.addReaction(reviewId, userId, true);
    }

    @Override
    public void addDislike(Long reviewId, Long userId) {
        checkReviewExists(reviewId);
        checkUserExists(userId);

        log.info("Пользователь с id {} поставил дизлайк отзыву с id {}", userId, reviewId);

        reviewStorage.addReaction(reviewId, userId, false);
    }

    @Override
    public void removeLike(Long reviewId, Long userId) {
        checkReviewExists(reviewId);
        checkUserExists(userId);

        log.info("Пользователь с id {} удалил лайк у отзыва с id {}", userId, reviewId);

        reviewStorage.removeReaction(reviewId, userId, true);
    }

    @Override
    public void removeDislike(Long reviewId, Long userId) {
        checkReviewExists(reviewId);
        checkUserExists(userId);

        log.info("Пользователь с id {} удалил дизлайк у отзыва с id {}", userId, reviewId);

        reviewStorage.removeReaction(reviewId, userId, false);
    }

    private void addReviewEvent(Review review, Operation operation) {
        Event event = new Event(
                null,
                System.currentTimeMillis(),
                review.getUserId(),
                EventType.REVIEW,
                operation,
                review.getReviewId()
        );

        eventStorage.addEvent(event);
    }

    private void validate(Review review) {
        if (review.getContent() == null || review.getContent().isBlank()) {
            log.error("Текст отзыва не может быть пустым");
            throw new ConditionsNotMetException("Текст отзыва не может быть пустым");
        }

        if (review.getIsPositive() == null) {
            log.error("Должен быть указан тип отзыва");
            throw new ConditionsNotMetException("Должен быть указан тип отзыва");
        }
    }

    private void checkReviewExists(Long id) {
        if (!reviewStorage.containsKey(id)) {
            throw new NotFoundException(String.format("Отзыв с id = %d не найден", id));
        }
    }

    private void checkFilmExists(Long id) {
        if (!filmStorage.containsKey(id)) {
            throw new NotFoundException(String.format("Фильм с id = %d не найден", id));
        }
    }

    private void checkUserExists(Long id) {
        if (!userStorage.containsKey(id)) {
            throw new NotFoundException(String.format("Пользователь с id = %d не найден", id));
        }
    }
}