package ru.yandex.practicum.filmorate.model.film;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Data
public class Film {
    Long id;
    @NotBlank
    String name;
    String description;
    LocalDate releaseDate;
    Long duration;
    Set<Long> likes = new HashSet<>();
    Set<Genre> genres = new HashSet<>();
    Set<Director> directors = new HashSet<>();
    Mpa mpa;
}
