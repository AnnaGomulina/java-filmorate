package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.User;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
@Repository
public class UserDbStorage implements UserStorage {
    private final JdbcTemplate jdbcTemplate;

    @Override
    public long put(User user) {
        String query = "INSERT INTO users(email, login, name, birthday) VALUES(?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement preparedStatement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
            preparedStatement.setString(1, user.getEmail());
            preparedStatement.setString(2, user.getLogin());
            preparedStatement.setString(3, user.getName());
            preparedStatement.setDate(4, Date.valueOf(user.getBirthday()));
            return preparedStatement;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    @Override
    public User update(User user) {
        jdbcTemplate.update("UPDATE users SET email = ?, login = ?, name = ?, birthday = ? WHERE id = ?",
                user.getEmail(), user.getLogin(), user.getName(), user.getBirthday(), user.getId());
        return get(user.getId());
    }

    @Override
    public boolean containsKey(Long id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    @Override
    public User get(Long id) {
        return jdbcTemplate.queryForObject("SELECT * FROM users WHERE id = ?", new UserRowMapper(), id);
    }

    @Override
    public Collection<User> getAll() {
        return jdbcTemplate.query("SELECT * FROM users", new UserRowMapper());
    }

    @Override
    public void addFriend(Long userId, Long friendId) {
        jdbcTemplate.update("MERGE INTO friendship(from_user_id, to_user_id) KEY(from_user_id, to_user_id) "
                + "VALUES(?, ?)", userId, friendId);
    }

    @Override
    public void removeFriend(Long userId, Long friendId) {
        jdbcTemplate.update("DELETE FROM friendship WHERE from_user_id = ? AND to_user_id = ?",
                userId, friendId);
    }

    @Override
    public Collection<User> getFriends(Long userId) {
        return jdbcTemplate.query(
                "SELECT u.* FROM users u JOIN friendship f ON f.to_user_id = u.id WHERE f.from_user_id = ?",
                new UserRowMapper(), userId);
    }

    @Override
    public Collection<User> getCommonFriends(Long userId, Long otherId) {
        return jdbcTemplate.query(
                "SELECT u.* FROM users u WHERE u.id IN ("
                        + "SELECT to_user_id FROM friendship WHERE from_user_id = ? "
                        + "INTERSECT "
                        + "SELECT to_user_id FROM friendship WHERE from_user_id = ?)",
                new UserRowMapper(), userId, otherId);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        List<Long> reviewIds = jdbcTemplate.queryForList(
                "SELECT review_id FROM review_like WHERE user_id = ?", Long.class, id);
        jdbcTemplate.update("DELETE FROM review_like WHERE user_id = ?", id);
        for (Long reviewId : reviewIds) {
            jdbcTemplate.update("UPDATE reviews SET useful = (SELECT COALESCE(SUM(CASE WHEN rl.is_positive THEN 1 "
                    + "ELSE -1 END), 0) FROM review_like rl WHERE rl.review_id = reviews.review_id) "
                    + "WHERE review_id = ?", reviewId);
        }
        jdbcTemplate.update("DELETE FROM friendship WHERE from_user_id = ? OR to_user_id = ?", id, id);
        jdbcTemplate.update("DELETE FROM film_like WHERE user_id = ?", id);
        jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
    }
}
