package es.udc.paproject.backend.test.rest.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import es.udc.paproject.backend.model.entities.Movie;
import es.udc.paproject.backend.model.entities.Room;
import es.udc.paproject.backend.model.entities.Session;
import es.udc.paproject.backend.model.exceptions.InstanceNotFoundException;
import es.udc.paproject.backend.model.services.CatalogService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class CatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CatalogService catalogService;

    @Test
    public void testFindNowPlayingMoviesReturnsOkStatus() throws Exception {
        when(catalogService.findNowPlayingMovies(any(LocalDate.class))).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/catalog/movies")
                .param("date", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    public void testFindNowPlayingMoviesGroupsSessionsByMovie() throws Exception {
        LocalDate today = LocalDate.now();
        Movie movie1 = new Movie("Movie 1", "Summary", 120);
        movie1.setId(1L);
        Movie movie2 = new Movie("Movie 2", "Summary", 90);
        movie2.setId(2L);
        Room room = new Room("Room", 50);

        Session session1 = new Session(movie1, room, today.atTime(18, 0), new BigDecimal("5.00"));
        session1.setId(10L);
        Session session2 = new Session(movie1, room, today.atTime(22, 0), new BigDecimal("5.00"));
        session2.setId(11L);
        Session session3 = new Session(movie2, room, today.atTime(20, 0), new BigDecimal("5.00"));
        session3.setId(12L);

        List<Session> sessions = new ArrayList<>(List.of(session1, session2, session3));
        when(catalogService.findNowPlayingMovies(today)).thenReturn(sessions);

        mockMvc.perform(get("/catalog/movies")
                .param("date", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Movie 1"))
                .andExpect(jsonPath("$[0].sessions.length()").value(2))
                .andExpect(jsonPath("$[0].sessions[0].id").value(10))
                .andExpect(jsonPath("$[0].sessions[1].id").value(11))
                .andExpect(jsonPath("$[1].title").value("Movie 2"))
                .andExpect(jsonPath("$[1].sessions.length()").value(1));

        verify(catalogService).findNowPlayingMovies(today);
    }

    @Test
    public void testFindMovieReturnsOkStatus() throws Exception {
        Movie movie = new Movie("Title", "Summary", 120);
        movie.setId(1L);
        when(catalogService.findMovie(1L)).thenReturn(movie);

        mockMvc.perform(get("/catalog/movies/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Title"))
                .andExpect(jsonPath("$.summary").value("Summary"))
                .andExpect(jsonPath("$.duration").value(120));
    }

    @Test
    public void testFindMovieWithNonExistentIdReturnsNotFound() throws Exception {
        when(catalogService.findMovie(999L)).thenThrow(new InstanceNotFoundException("Movie", 999L));

        mockMvc.perform(get("/catalog/movies/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testFindSessionReturnsOkStatus() throws Exception {
        Movie movie = new Movie("Title", "Summary", 120);
        Room room = new Room("Room", 50);
        Session session = new Session(movie, room, LocalDateTime.now().plusDays(1), new BigDecimal("5.00"));
        session.setId(1L);
        when(catalogService.findSession(1L)).thenReturn(session);

        mockMvc.perform(get("/catalog/sessions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.movieTitle").value("Title"))
                .andExpect(jsonPath("$.roomName").value("Room"))
                .andExpect(jsonPath("$.price").value(5.00))
                .andExpect(jsonPath("$.duration").value(120))
                .andExpect(jsonPath("$.availableTickets").value(50));
    }
}