package es.udc.paproject.backend.test.model.services;

import es.udc.paproject.backend.model.entities.MovieDao;
import es.udc.paproject.backend.model.entities.SessionDao;
import es.udc.paproject.backend.model.exceptions.InvalidDateException;
import es.udc.paproject.backend.model.services.CatalogServiceImpl;
import net.jqwik.api.*;
import net.jqwik.api.lifecycle.BeforeProperty;
import net.jqwik.time.api.Dates;
import org.junit.jupiter.api.DisplayName;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

public class CatalogServicePropertyTest {

    @Mock
    private MovieDao movieDao;

    @Mock
    private SessionDao sessionDao;

    @InjectMocks
    private CatalogServiceImpl catalogService;

    @BeforeProperty
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Property
    @DisplayName("Datos Aleatorios: Datas anteriores ao día actual deben lanzar InvalidDateException")
    void pastDatesShouldBeRejected(@ForAll("pastDates") LocalDate pastDate) {
        assertThrows(InvalidDateException.class, () -> {
            catalogService.findNowPlayingMovies(pastDate);
        });
    }

    @Property
    @DisplayName("Datos Aleatorios: Datas posteriores a 6 días vista deben lanzar InvalidDateException")
    void tooFarFutureDatesShouldBeRejected(@ForAll("tooFarFutureDates") LocalDate futureDate) {
        assertThrows(InvalidDateException.class, () -> {
            catalogService.findNowPlayingMovies(futureDate);
        });
    }

    @Provide
    Arbitrary<LocalDate> pastDates() {
        return Dates.dates().between(LocalDate.of(2020, 1, 1), LocalDate.now().minusDays(1));
    }

    @Provide
    Arbitrary<LocalDate> tooFarFutureDates() {
        return Dates.dates().between(LocalDate.now().plusDays(7), LocalDate.of(2030, 12, 31));
    }
}