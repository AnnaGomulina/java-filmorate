package ru.yandex.practicum.filmorate.storage;

import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.model.User;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class InMemoryUserStorage implements UserStorage {
    private final Map<Long, User> users = new HashMap<>();
    private final Map<Long, Set<Long>> friendships = new HashMap<>();

    @Override
    public long put(User user) {
        long id = users.keySet()
                .stream()
                .mapToLong(i -> i)
                .max()
                .orElse(0) + 1;
        user.setId(id);
        users.put(id, user);
        return id;
    }

    @Override
    public User update(User user) {
        users.put(user.getId(), user);
        return user;
    }

    @Override
    public boolean containsKey(Long id) {
        return users.containsKey(id);
    }

    @Override
    public User get(Long id) {
        return users.get(id);
    }

    @Override
    public Collection<User> getAll() {
        return users.values();
    }

    @Override
    public void addFriend(Long userId, Long friendId) {
        friendships.computeIfAbsent(userId, id -> new HashSet<>()).add(friendId);
    }

    @Override
    public void removeFriend(Long userId, Long friendId) {
        Set<Long> friends = friendships.get(userId);
        if (friends != null) {
            friends.remove(friendId);
        }
    }

    @Override
    public Collection<User> getFriends(Long userId) {
        Set<Long> friendIds = friendships.get(userId);
        if (friendIds == null) {
            return List.of();
        }
        return friendIds.stream()
                .map(users::get)
                .toList();
    }

    @Override
    public Collection<User> getCommonFriends(Long userId, Long otherId) {
        Set<Long> friendIds = friendships.get(userId);
        Set<Long> otherFriends = friendships.get(otherId);
        if (friendIds == null || otherFriends == null) {
            return List.of();
        }
        return friendIds.stream()
                .filter(otherFriends::contains)
                .map(users::get)
                .toList();
    }

    @Override
    public void delete(Long id) {
        users.remove(id);
        friendships.remove(id);
        for (Set<Long> friends : friendships.values()) {
            friends.remove(id);
        }
    }
}
