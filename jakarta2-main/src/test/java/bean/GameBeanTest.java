package bean;

import entity.User;
import entity.GameRoom;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ExternalContext;
import java.util.Map;
import java.util.HashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import facadeLocal.GameFacadeLocal;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameBeanTest {
    @Mock GameFacadeLocal service;
    @InjectMocks GameBean bean;

    @Mock MockedStatic<FacesContext> current;
    @Mock FacesContext faces;
    @Mock ExternalContext external;
    private final User user = new User();
    private final Map<String, Object> session = new HashMap<>();

    @BeforeEach
    void signIn() {
        user.setId(7L);
        session.put("user", user);
        current.when(FacesContext::getCurrentInstance).thenReturn(faces);
        when(faces.getExternalContext()).thenReturn(external);
        when(external.getSessionMap()).thenReturn(session);
    }

    @Test
    void guestCannotCreateOrJoinByCode() {
        session.clear();
        assertEquals("/auth/login.xhtml?faces-redirect=true", bean.createRoomAndJoin());
        assertEquals("/auth/login.xhtml?faces-redirect=true", bean.joinRoomByCode("ABC"));
        verifyNoInteractions(service);
    }

    @Test
    void creatorBecomesFirstDrawer() {
        GameRoom room = new GameRoom();
        room.setRoomCode("ABC");
        when(service.createRoom()).thenReturn(room);

        assertEquals("game_room?faces-redirect=true&oda=ABC", bean.createRoomAndJoin());
        assertEquals(user.getId(), room.getDrawerUserId());
        assertEquals("OYNUYOR", room.getStatus());
        verify(service).update(room);
    }

    @Test
    void joiningExistingRoomDoesNotCreateDuplicate() {
        GameRoom room = new GameRoom();
        room.setRoomCode("ABC");
        when(service.findRoomByCode("ABC")).thenReturn(room);

        assertEquals("game_room?faces-redirect=true&oda=ABC", bean.joinRoomByCode("ABC"));
        assertSame(room, bean.getCurrentRoom());
        verify(service).findRoomByCode("ABC");
        verifyNoMoreInteractions(service);
    }
}
