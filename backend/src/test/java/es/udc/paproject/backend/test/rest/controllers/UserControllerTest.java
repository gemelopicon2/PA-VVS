package es.udc.paproject.backend.test.rest.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import es.udc.paproject.backend.model.entities.User;
import es.udc.paproject.backend.model.exceptions.IncorrectLoginException;
import es.udc.paproject.backend.model.exceptions.IncorrectPasswordException;
import es.udc.paproject.backend.model.services.UserService;
import es.udc.paproject.backend.rest.common.JwtGenerator;
import es.udc.paproject.backend.rest.common.JwtInfo;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private JwtGenerator jwtGenerator;

    @Test
    public void testSignUpReturnsCreatedStatus() throws Exception {
        String requestBody = "{\"userName\": \"user\", \"password\": \"pass\", \"firstName\": \"N\", \"lastName\": \"L\", \"email\": \"e@udc.es\"}";
        
        doAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(1L);
            u.setRole(User.RoleType.USER);
            return null;
        }).when(userService).signUp(any(User.class));
        
        when(jwtGenerator.generate(any(JwtInfo.class))).thenReturn("fake-jwt-token");

        mockMvc.perform(post("/users/signUp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/users/signUp/1")))
                .andExpect(jsonPath("$.serviceToken").value("fake-jwt-token"))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.userName").value("user"))
                .andExpect(jsonPath("$.user.role").value("USER"));
    }

    @Test
    public void testLoginReturnsOkStatus() throws Exception {
        String requestBody = "{\"userName\": \"user\", \"password\": \"pass\"}";
        User mockUser = new User("user", "pass", "N", "L", "e@udc.es");
        mockUser.setId(1L);
        mockUser.setRole(User.RoleType.USER);
        
        when(userService.login(anyString(), anyString())).thenReturn(mockUser);
        when(jwtGenerator.generate(any(JwtInfo.class))).thenReturn("fake-jwt-token");

        mockMvc.perform(post("/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceToken").value("fake-jwt-token"))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.userName").value("user"))
                .andExpect(jsonPath("$.user.role").value("USER"));

        verify(userService).login("user", "pass");
    }

    @Test
    public void testLoginWithIncorrectPasswordReturnsNotFound() throws Exception {
        String requestBody = "{\"userName\": \"user\", \"password\": \"wrong\"}";
        when(userService.login("user", "wrong")).thenThrow(new IncorrectLoginException("user", "wrong"));

        mockMvc.perform(post("/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.globalError").isNotEmpty());
    }

    @Test
    public void testLoginFromServiceTokenReturnsSameToken() throws Exception {
        User mockUser = new User("user", "pass", "N", "L", "e@udc.es");
        mockUser.setId(1L);
        mockUser.setRole(User.RoleType.SELLER);
        when(userService.loginFromId(1L)).thenReturn(mockUser);

        mockMvc.perform(post("/users/loginFromServiceToken")
                .requestAttr("userId", 1L)
                .requestAttr("serviceToken", "previous-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceToken").value("previous-token"))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.role").value("SELLER"));
    }

    @Test
    @WithMockUser(roles = "USER")
    public void testUpdateProfileAsOwnerReturnsOkStatus() throws Exception {
        String requestBody = "{\"firstName\": \"NewN\", \"lastName\": \"NewL\", \"email\": \"new@udc.es\"}";
        User mockUser = new User("user", "pass", "NewN", "NewL", "new@udc.es");
        mockUser.setId(1L);
        mockUser.setRole(User.RoleType.USER); 
        
        when(userService.updateProfile(anyLong(), anyString(), anyString(), anyString())).thenReturn(mockUser);

        mockMvc.perform(put("/users/1")
                .requestAttr("userId", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("NewN"))
                .andExpect(jsonPath("$.lastName").value("NewL"))
                .andExpect(jsonPath("$.email").value("new@udc.es"));

        verify(userService).updateProfile(1L, "NewN", "NewL", "new@udc.es");
    }

    @Test
    @WithMockUser(roles = "USER")
    public void testUpdateProfileAsDifferentUserReturnsForbidden() throws Exception {
        String requestBody = "{\"firstName\": \"NewN\", \"lastName\": \"NewL\", \"email\": \"new@udc.es\"}";

        mockMvc.perform(put("/users/1")
                .requestAttr("userId", 2L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isForbidden());

        verify(userService, never()).updateProfile(anyLong(), anyString(), anyString(), anyString());
    }

    @Test
    @WithMockUser(roles = "USER")
    public void testChangePasswordAsOwnerReturnsNoContent() throws Exception {
        String requestBody = "{\"oldPassword\": \"old\", \"newPassword\": \"new\"}";

        mockMvc.perform(post("/users/1/changePassword")
                .requestAttr("userId", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNoContent());

        verify(userService).changePassword(1L, "old", "new");
    }

    @Test
    @WithMockUser(roles = "USER")
    public void testChangePasswordAsDifferentUserReturnsForbidden() throws Exception {
        String requestBody = "{\"oldPassword\": \"old\", \"newPassword\": \"new\"}";

        mockMvc.perform(post("/users/1/changePassword")
                .requestAttr("userId", 2L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isForbidden());

        verify(userService, never()).changePassword(anyLong(), anyString(), anyString());
    }

    @Test
    @WithMockUser(roles = "USER")
    public void testChangePasswordWithIncorrectOldPasswordReturnsNotFound() throws Exception {
        String requestBody = "{\"oldPassword\": \"wrong\", \"newPassword\": \"new\"}";
        doThrow(new IncorrectPasswordException()).when(userService).changePassword(1L, "wrong", "new");

        mockMvc.perform(post("/users/1/changePassword")
                .requestAttr("userId", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.globalError").isNotEmpty());
    }
}