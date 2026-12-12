package ru.yandex.practicum.filmorate.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.filmorate.exception.ConditionsNotMetException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.model.film.Director;
import ru.yandex.practicum.filmorate.service.FilmServiceImpl;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryDirectorStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryFilmStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryGenreStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryMpaStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryUserStorage;

import java.time.LocalDate;
import java.util.Collection;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class FilmControllerTest {

    private FilmController filmController;
    private InMemoryDirectorStorage directorStorage;

    @BeforeEach
    void setUp() {
        directorStorage = new InMemoryDirectorStorage();
        filmController = new FilmController(new FilmServiceImpl(
                new InMemoryFilmStorage(),
                new InMemoryUserStorage(),
                new InMemoryMpaStorage(),
                new InMemoryGenreStorage(),
                new InMemoryDirectorStorage(),
                mock(EventStorage.class)
        ));
    }

    private Film createValidFilm() {
        Film film = new Film();
        film.setName("Test Film");
        film.setDescription("Test Description");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(120L);
        return film;
    }

    @Test
    void addFilm_valid() {
        Film film = createValidFilm();
        Film added = filmController.addFilm(film);

        assertNotNull(added.getId());
        assertEquals(1L, added.getId());
        assertEquals("Test Film", added.getName());
        assertEquals("Test Description", added.getDescription());
        assertEquals(LocalDate.of(2000, 1, 1), added.getReleaseDate());
        assertEquals(120L, added.getDuration());

        Collection<Film> all = filmController.findAll();
        assertEquals(1, all.size());
        assertTrue(all.contains(added));
    }

    @Test
    void addFilm_incrementingIds() {
        Film first = createValidFilm();
        Film second = createValidFilm();
        second.setName("Second Film");

        Film addedFirst = filmController.addFilm(first);
        Film addedSecond = filmController.addFilm(second);

        assertEquals(1L, addedFirst.getId());
        assertEquals(2L, addedSecond.getId());
        assertEquals(2, filmController.findAll().size());
    }

    @Test
    void addFilm_nullName() {
        Film film = createValidFilm();
        film.setName(null);

        ConditionsNotMetException ex = assertThrows(
                ConditionsNotMetException.class,
                () -> filmController.addFilm(film)
        );
        assertEquals("Название не может быть пустым", ex.getMessage());
    }

    @Test
    void addFilm_blankName() {
        Film film = createValidFilm();
        film.setName("   ");

        ConditionsNotMetException ex = assertThrows(
                ConditionsNotMetException.class,
                () -> filmController.addFilm(film)
        );
        assertEquals("Название не может быть пустым", ex.getMessage());
    }

    @Test
    void addFilm_descriptionTooLong() {
        Film film = createValidFilm();
        film.setDescription("a".repeat(201));

        ConditionsNotMetException ex = assertThrows(
                ConditionsNotMetException.class,
                () -> filmController.addFilm(film)
        );
        assertEquals("Максимальная длина описания — 200 символов", ex.getMessage());
    }

    @Test
    void addFilm_description200Chars() {
        Film film = createValidFilm();
        film.setDescription("a".repeat(200));

        assertDoesNotThrow(() -> filmController.addFilm(film));
    }

    @Test
    void addFilm_releaseDateBefore1895() {
        Film film = createValidFilm();
        film.setReleaseDate(LocalDate.of(1895, 12, 27));

        ConditionsNotMetException ex = assertThrows(
                ConditionsNotMetException.class,
                () -> filmController.addFilm(film)
        );
        assertEquals("Дата релиза — не раньше 28 декабря 1895 года", ex.getMessage());
    }

    @Test
    void addFilm_releaseDate1895_12_28() {
        Film film = createValidFilm();
        film.setReleaseDate(LocalDate.of(1895, 12, 28));

        assertDoesNotThrow(() -> filmController.addFilm(film));
    }

    @Test
    void addFilm_negativeDuration() {
        Film film = createValidFilm();
        film.setDuration(-1L);

        ConditionsNotMetException ex = assertThrows(
                ConditionsNotMetException.class,
                () -> filmController.addFilm(film)
        );
        assertEquals(
                "Продолжительность фильма должна быть положительным числом",
                ex.getMessage()
        );
    }

    @Test
    void addFilm_zeroDuration() {
        Film film = createValidFilm();
        film.setDuration(0L);

        assertDoesNotThrow(() -> filmController.addFilm(film));
    }

    @Test
    void update_existingFilm() {
        Film original = createValidFilm();
        Film added = filmController.addFilm(original);

        Film update = new Film();
        update.setId(added.getId());
        update.setName("Updated Name");
        update.setDescription("Updated Description");
        update.setReleaseDate(LocalDate.of(2010, 5, 5));
        update.setDuration(150L);

        Film result = filmController.update(update);

        assertEquals(added.getId(), result.getId());
        assertEquals("Updated Name", result.getName());
        assertEquals("Updated Description", result.getDescription());
        assertEquals(LocalDate.of(2010, 5, 5), result.getReleaseDate());
        assertEquals(150L, result.getDuration());

        Collection<Film> all = filmController.findAll();
        assertEquals(1, all.size());
        assertEquals(result, all.iterator().next());
    }

    @Test
    void update_idNotFound() {
        Film update = createValidFilm();
        update.setId(999L);

        NotFoundException ex = assertThrows(
                NotFoundException.class,
                () -> filmController.update(update)
        );
        assertEquals("Фильм с id = 999 не найден", ex.getMessage());
    }

    @Test
    void update_invalidName() {
        Film original = createValidFilm();
        Film added = filmController.addFilm(original);

        Film update = createValidFilm();
        update.setId(added.getId());
        update.setName(null);

        assertThrows(ConditionsNotMetException.class, () -> filmController.update(update));
    }

    @Test
    void update_descriptionTooLong() {
        Film original = createValidFilm();
        Film added = filmController.addFilm(original);

        Film update = createValidFilm();
        update.setId(added.getId());
        update.setDescription("a".repeat(201));

        assertThrows(ConditionsNotMetException.class, () -> filmController.update(update));
    }

    @Test
    void update_invalidReleaseDate() {
        Film original = createValidFilm();
        Film added = filmController.addFilm(original);

        Film update = createValidFilm();
        update.setId(added.getId());
        update.setReleaseDate(LocalDate.of(1895, 12, 27));

        assertThrows(ConditionsNotMetException.class, () -> filmController.update(update));
    }

    @Test
    void update_invalidDuration() {
        Film original = createValidFilm();
        Film added = filmController.addFilm(original);

        Film update = createValidFilm();
        update.setId(added.getId());
        update.setDuration(-5L);

        assertThrows(ConditionsNotMetException.class, () -> filmController.update(update));
    }

    @Test
    void findAll_emptyInitially() {
        assertTrue(filmController.findAll().isEmpty());
    }

    @Test
    void findAll_returnsAllFilms() {
        Film first = createValidFilm();
        Film second = createValidFilm();
        second.setName("Second");

        filmController.addFilm(first);
        filmController.addFilm(second);

        Collection<Film> all = filmController.findAll();
        assertEquals(2, all.size());
    }

    @Test
    void popularFilms_negativeCount() {
        ConditionsNotMetException ex = assertThrows(
                ConditionsNotMetException.class,
                () -> filmController.popularFilms(-1L, null, null)
        );
        assertEquals(
                "Количество фильмов не может быть отрицательным",
                ex.getMessage()
        );
    }

    @Test
    void searchFilms_byTitle() {
        Film first = createValidFilm();
        first.setName("Тёмный рыцарь");
        filmController.addFilm(first);

        Film second = createValidFilm();
        second.setName("Интерстеллар");
        filmController.addFilm(second);

        assertEquals(1, filmController.searchFilms("рыцарь", "title").size());
        assertEquals(1, filmController.searchFilms("РЫЦАРЬ", "title").size());
        assertEquals(1, filmController.searchFilms("интер", "title").size());
        assertTrue(filmController.searchFilms("аватар", "title").isEmpty());
    }

    @Test
    void searchFilms_byDirector() {
        Director director = new Director(null, "Кристофер Нолан");
        director.setId(directorStorage.put(director));

        Film first = createValidFilm();
        first.setDirectors(java.util.Set.of(director));
        filmController.addFilm(first);

        Film second = createValidFilm();
        filmController.addFilm(second);

        assertEquals(1, filmController.searchFilms("нолан", "director").size());
        assertEquals(1, filmController.searchFilms("НОЛАН", "director").size());
        assertTrue(filmController.searchFilms("спилберг", "director").isEmpty());
    }

    @Test
    void searchFilms_byTitleAndDirector() {
        Director director = new Director(null, "Кристофер Нолан");
        director.setId(directorStorage.put(director));

        Film film = createValidFilm();
        film.setName("Нолан: Тёмный рыцарь");
        film.setDirectors(java.util.Set.of(director));
        filmController.addFilm(film);

        Film second = createValidFilm();
        second.setName("Интерстеллар");
        filmController.addFilm(second);

        assertEquals(1, filmController.searchFilms("рыцарь", "title,director").size());
        assertEquals(1, filmController.searchFilms("нолан", "title,director").size());
        assertEquals(1, filmController.searchFilms("интер", "title,director").size());
        assertTrue(filmController.searchFilms("спилберг", "title,director").isEmpty());
    }

    @Test
    void searchFilms_invalidSearchField() {
        assertThrows(
                ConditionsNotMetException.class,
                () -> filmController.searchFilms("тест", "название")
        );
    }
}