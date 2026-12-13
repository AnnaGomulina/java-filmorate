package ru.yandex.practicum.filmorate.model;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class Review {
    Long reviewId;
    @NotBlank
    String content;
    Boolean isPositive;
    Long userId;
    Long filmId;
    Long useful;
}
