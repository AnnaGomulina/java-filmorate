package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.Review;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Collection;

@RequiredArgsConstructor
@Repository
public class ReviewDbStorage implements ReviewStorage {
    private static final long DEFAULT_COUNT = 10;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public long put(Review review) {
        String query = "INSERT INTO reviews(content, is_positive, user_id, film_id) VALUES(?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
            preparedStatement.setString(1, review.getContent());
            preparedStatement.setBoolean(2, review.getIsPositive());
            preparedStatement.setLong(3, review.getUserId());
            preparedStatement.setLong(4, review.getFilmId());
            return preparedStatement;
        }, keyHolder);
        long id = keyHolder.getKey().longValue();
        return id;
    }

    @Override
    public Review update(Review review) {
        jdbcTemplate.update("UPDATE reviews SET content = ?, is_positive = ? WHERE review_id = ?",
                review.getContent(), review.getIsPositive(), review.getReviewId());
        return get(review.getReviewId());
    }

    @Override
    public Review delete(Review review) {
        Review deleted = get(review.getReviewId());
        jdbcTemplate.update("DELETE FROM reviews WHERE review_id = ?", review.getReviewId());
        return deleted;
    }

    @Override
    public Review get(Long id) {
        return jdbcTemplate.queryForObject("SELECT * FROM reviews WHERE review_id = ?",
                new ReviewRowMapper(), id);
    }

    @Override
    public boolean containsKey(Long id) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reviews WHERE review_id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    @Override
    public Collection<Review> getAll(Long filmId, Long count) {
        String query = "SELECT * FROM reviews WHERE (? IS NULL OR film_id = ?) "
                + "ORDER BY useful DESC, review_id LIMIT ?";
        return jdbcTemplate.query(query, new ReviewRowMapper(), filmId, filmId,
                count == null ? DEFAULT_COUNT : count);
    }

    @Override
    @Transactional
    public void addReaction(Long reviewId, Long userId, boolean isPositive) {
        jdbcTemplate.update("MERGE INTO review_like(review_id, user_id, is_positive) KEY(review_id, user_id) "
                + "VALUES(?, ?, ?)", reviewId, userId, isPositive);
        recalculateUseful(reviewId);
    }

    @Override
    @Transactional
    public void removeReaction(Long reviewId, Long userId, boolean isPositive) {
        jdbcTemplate.update("DELETE FROM review_like WHERE review_id = ? AND user_id = ? AND is_positive = ?",
                reviewId, userId, isPositive);
        recalculateUseful(reviewId);
    }

    private void recalculateUseful(Long reviewId) {
        String query = "UPDATE reviews SET useful = (SELECT COALESCE(SUM(CASE WHEN rl.is_positive THEN 1 "
                + "ELSE -1 END), 0) FROM review_like rl WHERE rl.review_id = reviews.review_id) "
                + "WHERE review_id = ?";
        jdbcTemplate.update(query, reviewId);
    }
}
