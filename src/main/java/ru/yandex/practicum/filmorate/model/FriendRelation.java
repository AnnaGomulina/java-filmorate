package ru.yandex.practicum.filmorate.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FriendRelation {
    Long user1;
    Long user2;
    Status status;

    public enum Status {
        APPROVED,
        NOT_APPROVED
    }
}
