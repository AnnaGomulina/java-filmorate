package ru.yandex.practicum.filmorate.service;

import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;
import ru.yandex.practicum.filmorate.model.Review;

import java.util.Collection;

@Service
public interface ReviewService {

    Review addReview(@RequestBody Review review);

    Review update(@RequestBody Review review);

    void delete(Long id);

    Review findById(Long id);

    Collection<Review> findAll(Long filmId, Long count);

    void addLike(Long reviewId, Long userId);

    void addDislike(Long reviewId, Long userId);

    void removeLike(Long reviewId, Long userId);

    void removeDislike(Long reviewId, Long userId);
}
