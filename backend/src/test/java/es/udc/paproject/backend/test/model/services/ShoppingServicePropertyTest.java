package es.udc.paproject.backend.test.model.services;

import es.udc.paproject.backend.model.entities.PurchaseDao;
import es.udc.paproject.backend.model.entities.Session;
import es.udc.paproject.backend.model.entities.SessionDao;
import es.udc.paproject.backend.model.entities.User;
import es.udc.paproject.backend.model.entities.UserDao;
import es.udc.paproject.backend.model.services.ShoppingServiceImpl;
import net.jqwik.api.*;
import net.jqwik.api.lifecycle.BeforeProperty;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

public class ShoppingServicePropertyTest {

    @Mock
    private UserDao userDao;

    @Mock
    private SessionDao sessionDao;

    @Mock
    private PurchaseDao purchaseDao;

    @InjectMocks
    private ShoppingServiceImpl shoppingService;

    @BeforeProperty
    void setUp() {
        MockitoAnnotations.openMocks(this);
        Session session = new Session();
        session.setDate(LocalDateTime.now().plusDays(1));
        session.setAvailableTickets(50);

        when(userDao.findById(1L)).thenReturn(Optional.of(new User()));
        when(sessionDao.findById(1L)).thenReturn(Optional.of(session));
    }

    @Tag("defecto") // Issue #1/#7
    @Property
    @Label("Datos Aleatorios: Cantidades de entradas menores ou iguais a cero deben ser rexeitadas")
    void buyTicketsShouldFailForNonPositiveTicketCount(
            @ForAll("nonPositiveTicketCounts") int invalidTickets) {

        assertThrows(IllegalArgumentException.class, () -> {
            shoppingService.buyTickets(1L, 1L, invalidTickets, "1234567890123456");
        });
    }

    @Tag("defecto") // Issue #1/#7
    @Property
    @Label("Datos Aleatorios: Cantidades de entradas superiores ao máximo permitido (10) deben ser rexeitadas")
    void buyTicketsShouldFailForExcessiveTicketCount(
            @ForAll("aboveMaxTicketCounts") int excessiveTickets) {

        assertThrows(IllegalArgumentException.class, () -> {
            shoppingService.buyTickets(1L, 1L, excessiveTickets, "1234567890123456");
        });
    }

    @Provide
    Arbitrary<Integer> nonPositiveTicketCounts() {
        return Arbitraries.integers().lessOrEqual(0);
    }

    @Provide
    Arbitrary<Integer> aboveMaxTicketCounts() {
        return Arbitraries.integers().between(11, 50);
    }
}