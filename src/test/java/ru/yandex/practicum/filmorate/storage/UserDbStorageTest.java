package ru.yandex.practicum.filmorate.storage;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@Import(UserDbStorage.class)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class UserDbStorageTest {
    private final UserDbStorage userStorage;

    private User newUser(String login) {
        User user = new User();
        user.setEmail(login + "@mail.ru");
        user.setLogin(login);
        user.setName("Имя " + login);
        user.setBirthday(LocalDate.of(1990, 1, 1));
        return user;
    }

    @Test
    void put_savesAndReturnsGeneratedId() {
        long id = userStorage.put(newUser("first"));

        assertThat(id).isPositive();
        User saved = userStorage.get(id);
        assertThat(saved.getEmail()).isEqualTo("first@mail.ru");
        assertThat(saved.getLogin()).isEqualTo("first");
        assertThat(saved.getName()).isEqualTo("Имя first");
        assertThat(saved.getBirthday()).isEqualTo(LocalDate.of(1990, 1, 1));
    }

    @Test
    void update_changesAllFields() {
        long id = userStorage.put(newUser("oldlogin"));

        User updated = new User();
        updated.setId(id);
        updated.setEmail("new@mail.ru");
        updated.setLogin("newlogin");
        updated.setName("Новое имя");
        updated.setBirthday(LocalDate.of(1995, 5, 5));
        userStorage.update(updated);

        User saved = userStorage.get(id);
        assertThat(saved.getEmail()).isEqualTo("new@mail.ru");
        assertThat(saved.getLogin()).isEqualTo("newlogin");
        assertThat(saved.getName()).isEqualTo("Новое имя");
        assertThat(saved.getBirthday()).isEqualTo(LocalDate.of(1995, 5, 5));
    }

    @Test
    void containsKey_trueForExistingAndFalseForMissing() {
        long id = userStorage.put(newUser("existing"));

        assertThat(userStorage.containsKey(id)).isTrue();
        assertThat(userStorage.containsKey(9999L)).isFalse();
    }

    @Test
    void getAll_returnsAllSavedUsers() {
        long id1 = userStorage.put(newUser("userone"));
        long id2 = userStorage.put(newUser("usertwo"));

        assertThat(userStorage.getAll())
                .extracting(User::getId)
                .contains(id1, id2);
    }

    @Test
    void addFriend_isOneSided() {
        long first = userStorage.put(newUser("first"));
        long second = userStorage.put(newUser("second"));

        userStorage.addFriend(first, second);

        assertThat(userStorage.getFriends(first))
                .extracting(User::getId)
                .containsExactly(second);
        assertThat(userStorage.getFriends(second)).isEmpty();
    }

    @Test
    void removeFriend_deletesOnlyOneDirection() {
        long first = userStorage.put(newUser("first"));
        long second = userStorage.put(newUser("second"));
        userStorage.addFriend(first, second);
        userStorage.addFriend(second, first);

        userStorage.removeFriend(first, second);

        assertThat(userStorage.getFriends(first)).isEmpty();
        assertThat(userStorage.getFriends(second))
                .extracting(User::getId)
                .containsExactly(first);
    }

    @Test
    void getCommonFriends_returnsIntersectionOfFriendLists() {
        long first = userStorage.put(newUser("first"));
        long second = userStorage.put(newUser("second"));
        long third = userStorage.put(newUser("third"));
        userStorage.addFriend(first, third);
        userStorage.addFriend(first, second);
        userStorage.addFriend(second, third);

        assertThat(userStorage.getCommonFriends(first, second))
                .extracting(User::getId)
                .containsExactly(third);
    }
}
