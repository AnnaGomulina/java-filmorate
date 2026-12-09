package ru.yandex.practicum.filmorate.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.filmorate.exception.ConditionsNotMetException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.model.film.Director;
import ru.yandex.practicum.filmorate.model.film.Film;
import ru.yandex.practicum.filmorate.service.DirectorServiceImpl;
import ru.yandex.practicum.filmorate.service.FilmServiceImpl;
import ru.yandex.practicum.filmorate.storage.InMemoryDirectorStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryFilmStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryGenreStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryMpaStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryUserStorage;
import ru.yandex.practicum.filmorate.storage.EventStorage;

import static org.mockito.Mockito.mock;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DirectorControllerTest {

    private DirectorController controller;
    private FilmController filmController;
    private InMemoryUserStorage userStorage;


    @BeforeEach
    void setUp() {
        InMemoryDirectorStorage directorStorage = new InMemoryDirectorStorage();
        userStorage = new InMemoryUserStorage();

        controller = new DirectorController(new DirectorServiceImpl(directorStorage));

        filmController = new FilmController(new FilmServiceImpl(
                new InMemoryFilmStorage(),
                userStorage,
                new InMemoryMpaStorage(),
                new InMemoryGenreStorage(),
                directorStorage,
                mock(EventStorage.class)
        ));
    }

    @Test
    void addDirector_valid() {
        Director added = controller.addDirector(new Director(null, "Quentin Tarantino"));

        assertNotNull(added.getId());
        assertEquals(1L, added.getId());
        assertEquals("Quentin Tarantino", added.getName());
        assertEquals(1, controller.findAll().size());
    }

    @Test
    void addDirector_blankOrNullName() {
        assertThrows(ConditionsNotMetException.class, () -> controller.addDirector(new Director(null, null)));
        assertThrows(ConditionsNotMetException.class, () -> controller.addDirector(new Director(null, "   ")));
    }

    @Test
    void getDirector_existingAndMissing() {
        Director added = controller.addDirector(new Director(null, "Guy Ritchie"));

        assertEquals(added, controller.getDirector(added.getId()));
        assertThrows(NotFoundException.class, () -> controller.getDirector(999L));
    }

    @Test
    void update_validAndNotFound() {
        Director added = controller.addDirector(new Director(null, "Old Name"));
        Director updated = controller.update(new Director(added.getId(), "New Name"));

        assertEquals(added.getId(), updated.getId());
        assertEquals("New Name", updated.getName());

        assertThrows(NotFoundException.class, () -> controller.update(new Director(999L, "Name")));
        assertThrows(ConditionsNotMetException.class, () -> controller.update(new Director(added.getId(), "")));
    }

    @Test
    void delete_existingAndMissing() {
        Director added = controller.addDirector(new Director(null, "To Delete"));
        controller.delete(added.getId());

        Collection<Director> all = controller.findAll();
        assertTrue(all.isEmpty());
        assertThrows(NotFoundException.class, () -> controller.delete(added.getId()));
    }

    @Test
    void getFilmsByDirector_sortedByYearAndLikes() {
        Director director = controller.addDirector(new Director(null, "Christopher Nolan"));

        Film film2010 = new Film();
        film2010.setName("Inception");
        film2010.setDescription("Desc");
        film2010.setReleaseDate(LocalDate.of(2010, 7, 16));
        film2010.setDuration(148L);
        film2010.setDirectors(Set.of(new Director(director.getId(), null)));
        Film saved2010 = filmController.addFilm(film2010);

        Film film2000 = new Film();
        film2000.setName("Memento");
        film2000.setDescription("Desc");
        film2000.setReleaseDate(LocalDate.of(2000, 9, 5));
        film2000.setDuration(113L);
        film2000.setDirectors(Set.of(new Director(director.getId(), null)));
        Film saved2000 = filmController.addFilm(film2000);

        long userId = userStorage.put(new User(null, "u@mail.ru", "login", "Name", LocalDate.of(1990, 1, 1)));
        filmController.addLike(saved2010.getId(), userId);

        List<Film> byYear = List.copyOf(filmController.getFilmsByDirector(director.getId(), "year"));
        assertEquals(List.of(saved2000.getId(), saved2010.getId()),
                byYear.stream().map(Film::getId).toList());

        List<Film> byLikes = List.copyOf(filmController.getFilmsByDirector(director.getId(), "likes"));
        assertEquals(List.of(saved2010.getId(), saved2000.getId()),
                byLikes.stream().map(Film::getId).toList());

        assertThrows(NotFoundException.class, () -> filmController.getFilmsByDirector(999L, "year"));
        assertThrows(ConditionsNotMetException.class,
                () -> filmController.getFilmsByDirector(director.getId(), "invalid"));
    }
}
