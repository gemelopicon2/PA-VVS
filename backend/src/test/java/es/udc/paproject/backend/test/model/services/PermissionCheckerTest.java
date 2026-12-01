package es.udc.paproject.backend.test.model.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import es.udc.paproject.backend.model.entities.User;
import es.udc.paproject.backend.model.entities.UserDao;
import es.udc.paproject.backend.model.exceptions.InstanceNotFoundException;
import es.udc.paproject.backend.model.exceptions.PermissionException;
import es.udc.paproject.backend.model.services.PermissionCheckerImpl;

@ExtendWith(MockitoExtension.class)
public class PermissionCheckerTest {

    private static final Long NON_EXISTENT_ID = -1L;

    @Mock
    private UserDao userDao;

    @InjectMocks
    private PermissionCheckerImpl permissionChecker;

    @Test
    public void testCheckUser() throws InstanceNotFoundException {

        User user = new User("user", "password", "firstName", "lastName", "user@udc.es");
        user.setId(1L);

        when(userDao.findById(1L)).thenReturn(Optional.of(user));

        assertSame(user, permissionChecker.checkUser(1L));

    }

    @Test
    public void testCheckNonExistentUser() {

        when(userDao.findById(NON_EXISTENT_ID)).thenReturn(Optional.empty());

        InstanceNotFoundException e = assertThrows(InstanceNotFoundException.class,
            () -> permissionChecker.checkUser(NON_EXISTENT_ID));

        assertEquals("project.entities.user", e.getName());
        assertEquals(NON_EXISTENT_ID, e.getKey());

    }
    @Test
    @Tag("defecto")
    @DisplayName("Defecto #2: checkPurchaseOwnership devolve null")
    public void testCheckPurchaseOwnershipReturnsUser() throws Exception {
        // Arrange
        User user = new User("viewer", "password", "firstName", "lastName", "viewer@udc.es");
        user.setId(1L);
        lenient().when(userDao.findById(1L)).thenReturn(Optional.of(user));

        // Act (Fallará con un NullPointerException o aserción fallida porque devuelve null siempre)
        User result = permissionChecker.checkPurchaseOwnership(1L, 1L);

        // Assert
        assertNotNull(result, "El método de verificación de propiedad no debería devolver null");
    }

    private User userWithRole(Long id, User.RoleType role) {
        User user = new User("user" + id, "password", "firstName", "lastName", "user" + id + "@udc.es");
        user.setId(id);
        user.setRole(role);
        lenient().when(userDao.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    @Tag("defecto")
    @DisplayName("Defecto #2: checkIsUserViewer cun USER debe devolver o usuario")
    public void testCheckIsUserViewerWithViewerReturnsUser() throws Exception {
        User user = userWithRole(1L, User.RoleType.USER);
        assertSame(user, permissionChecker.checkIsUserViewer(1L));
    }

    @Test
    @Tag("defecto")
    @DisplayName("Defecto #2: checkIsUserViewer cun SELLER debe lanzar PermissionException")
    public void testCheckIsUserViewerWithSellerThrowsPermissionException() {
        userWithRole(2L, User.RoleType.SELLER);
        assertThrows(PermissionException.class, () -> permissionChecker.checkIsUserViewer(2L));
    }

    @Test
    @Tag("defecto")
    @DisplayName("Defecto #2: checkIsUserSeller cun SELLER debe devolver o usuario")
    public void testCheckIsUserSellerWithSellerReturnsUser() throws Exception {
        User user = userWithRole(2L, User.RoleType.SELLER);
        assertSame(user, permissionChecker.checkIsUserSeller(2L));
    }

    @Test
    @Tag("defecto")
    @DisplayName("Defecto #2: checkIsUserSeller cun USER debe lanzar PermissionException")
    public void testCheckIsUserSellerWithViewerThrowsPermissionException() {
        userWithRole(1L, User.RoleType.USER);
        assertThrows(PermissionException.class, () -> permissionChecker.checkIsUserSeller(1L));
    }

}
