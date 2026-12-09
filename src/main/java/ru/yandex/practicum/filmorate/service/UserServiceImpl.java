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
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@RequiredArgsConstructor
@Service
public class UserServiceImpl implements UserService {

    @Qualifier("userDbStorage")
    private final UserStorage userStorage;

    @Qualifier("eventDbStorage")
    private final EventStorage eventStorage;

    @Qualifier("filmDbStorage")
    private final FilmStorage filmStorage;

    @Override
    public void addFriend(Long id1, Long id2) {
        checkUserExists(id1);
        checkUserExists(id2);

        boolean alreadyFriend = userStorage.getFriends(id1).stream()
                .anyMatch(friend -> friend.getId().equals(id2));

        if (!alreadyFriend) {
            userStorage.addFriend(id1, id2);

            Event event = new Event(
                    null,
                    System.currentTimeMillis(),
                    id1,
                    EventType.FRIEND,
                    Operation.ADD,
                    id2
            );

            eventStorage.addEvent(event);
        }

        log.info("Пользователь с id {} добавил друга с id {}", id1, id2);
    }

    @Override
    public void removeFriend(Long id1, Long id2) {
        checkUserExists(id1);
        checkUserExists(id2);

        boolean isFriend = userStorage.getFriends(id1).stream()
                .anyMatch(friend -> friend.getId().equals(id2));

        if (isFriend) {
            userStorage.removeFriend(id1, id2);

            Event event = new Event(
                    null,
                    System.currentTimeMillis(),
                    id1,
                    EventType.FRIEND,
                    Operation.REMOVE,
                    id2
            );

            eventStorage.addEvent(event);
        }

        log.info("Пользователь с id {} удалил друга с id {}", id1, id2);
    }

    @Override
    public Collection<User> mutualFriends(Long id1, Long id2) {
        checkUserExists(id1);
        checkUserExists(id2);

        log.info("Общие друзья пользователя с id {} с пользователем с id {}", id1, id2);

        return userStorage.getCommonFriends(id1, id2);
    }

    @Override
    public User addUser(User user) {
        if (user.getEmail() == null || user.getEmail().isBlank()
                || !user.getEmail().contains("@")) {
            throw new ConditionsNotMetException(
                    "Электронная почта не может быть пустой и должна содержать символ @"
            );
        }

        if (user.getLogin() == null || user.getLogin().isBlank()
                || user.getLogin().contains(" ")) {
            throw new ConditionsNotMetException(
                    "Логин не может быть пустым и содержать пробелы"
            );
        }

        if (user.getName() == null || user.getName().isBlank()) {
            user.setName(user.getLogin());
        }

        if (user.getBirthday().isAfter(LocalDate.now())) {
            throw new ConditionsNotMetException(
                    "Дата рождения не может быть в будущем"
            );
        }

        user.setId(userStorage.put(user));

        return userStorage.get(user.getId());
    }

    @Override
    public User update(User newUser) {
        if (newUser.getEmail() == null || newUser.getEmail().isBlank()
                || !newUser.getEmail().contains("@")) {
            throw new ConditionsNotMetException(
                    "Электронная почта не может быть пустой и должна содержать символ @"
            );
        }

        if (newUser.getLogin() == null || newUser.getLogin().isBlank()
                || newUser.getLogin().contains(" ")) {
            throw new ConditionsNotMetException(
                    "Логин не может быть пустым и содержать пробелы"
            );
        }

        if (newUser.getName() == null || newUser.getName().isBlank()) {
            newUser.setName(newUser.getLogin());
        }

        if (newUser.getBirthday().isAfter(LocalDate.now())) {
            throw new ConditionsNotMetException(
                    "Дата рождения не может быть в будущем"
            );
        }

        if (userStorage.containsKey(newUser.getId())) {
            userStorage.update(newUser);
            return userStorage.get(newUser.getId());
        }

        throw new NotFoundException(
                String.format("Пользователь с id = %d не найден", newUser.getId())
        );
    }

    @Override
    public Collection<User> findAll() {
        return userStorage.getAll();
    }

    @Override
    public Collection<User> usersFriends(Long id) {
        checkUserExists(id);
        return userStorage.getFriends(id);
    }

    @Override
    public Collection<Film> getRecommendations(Long userId) {
        checkUserExists(userId);

        Collection<Film> allFilms = filmStorage.getAll();

        Set<Long> userLikes = getLikedFilmIds(userId, allFilms);

        if (userLikes.isEmpty()) {
            return Set.of();
        }

        Long similarUserId = userStorage.getAll().stream()
                .map(User::getId)
                .filter(id -> !id.equals(userId))
                .map(id -> new UserSimilarity(id, getLikedFilmIds(id, allFilms)))
                .filter(similarity -> !similarity.likes().isEmpty())
                .max(Comparator.comparingInt(similarity ->
                        getCommonLikesCount(userLikes, similarity.likes())))
                .filter(similarity ->
                        getCommonLikesCount(userLikes, similarity.likes()) > 0)
                .map(UserSimilarity::userId)
                .orElse(null);

        if (similarUserId == null) {
            return Set.of();
        }

        Set<Long> similarUserLikes = getLikedFilmIds(similarUserId, allFilms);

        return allFilms.stream()
                .filter(film -> similarUserLikes.contains(film.getId()))
                .filter(film -> !userLikes.contains(film.getId()))
                .toList();
    }

    @Override
    public User findById(Long id) {
        checkUserExists(id);
        return userStorage.get(id);
    }

    @Override
    public void deleteUser(Long id) {
        checkUserExists(id);
        log.info("Пользователь с id {} удален", id);
        userStorage.delete(id);
    }

    @Override
    public Collection<Event> getFeed(Long id) {
        checkUserExists(id);
        return eventStorage.getFeed(id);
    }

    private Set<Long> getLikedFilmIds(Long userId, Collection<Film> films) {
        Set<Long> likedFilmIds = new HashSet<>();

        for (Film film : films) {
            if (film.getLikes().contains(userId)) {
                likedFilmIds.add(film.getId());
            }
        }

        return likedFilmIds;
    }

    private int getCommonLikesCount(Set<Long> firstLikes, Set<Long> secondLikes) {
        Set<Long> commonLikes = new HashSet<>(firstLikes);
        commonLikes.retainAll(secondLikes);
        return commonLikes.size();
    }

    private record UserSimilarity(Long userId, Set<Long> likes) {
    }

    private void checkUserExists(Long id) {
        if (!userStorage.containsKey(id)) {
            throw new NotFoundException(
                    String.format("Пользователь с id = %d не найден", id)
            );
        }
    }
}