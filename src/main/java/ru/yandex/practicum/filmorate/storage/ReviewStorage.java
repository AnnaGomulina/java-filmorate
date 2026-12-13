package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.Review;

import java.util.Collection;

public interface ReviewStorage {
    long put(Review review);

    Review update(Review review);

    Review delete(Review review);

    Review get(Long id);

    boolean containsKey(Long id);

    Collection<Review> getAll(Long filmId, Long count);

    void addReaction(Long reviewId, Long userId, boolean isPositive);

    void removeReaction(Long reviewId, Long userId, boolean isPositive);
}
