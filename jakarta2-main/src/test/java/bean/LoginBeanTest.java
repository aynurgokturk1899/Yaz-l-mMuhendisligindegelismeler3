package bean;

import entity.User;
import enums.RoleEnum;
import facadeLocal.UserFacadeLocal;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginBeanTest {
    @Mock UserFacadeLocal users;
    @Mock FacesContext faces;
    @Mock ExternalContext external;
    @Mock MockedStatic<FacesContext> current;
    @InjectMocks LoginBean bean;

    private final Map<String, Object> session = new HashMap<>();

    @BeforeEach
    void setUp() {
        current.when(FacesContext::getCurrentInstance).thenReturn(faces);
        when(faces.getExternalContext()).thenReturn(external);
        when(external.getSessionMap()).thenReturn(session);
    }

    private void credentials(String name, String password, RoleEnum role) {
        bean.setUsername(name);
        bean.setPassword(password);
        bean.setSelectedRole(role.name());
    }

    private void assertLogin(RoleEnum role, String page) {
        User user = new User();
        user.setRole(role);
        credentials("demo", "test-pass", role);
        when(users.login("demo", "test-pass", role.name())).thenReturn(user);

        assertEquals(page + "?faces-redirect=true", bean.login());
        assertSame(user, session.get("user"));
        assertSame(user, bean.getLoggedInUser());
    }

    @Test
    void patientOpensDashboard() {
        assertLogin(RoleEnum.PATIENT, "/app/dashboard.xhtml");
    }

    @Test
    void doctorOpensDoctorPanel() {
        assertLogin(RoleEnum.DOCTOR, "/panel/doctor_dashboard.xhtml");
    }

    @Test
    void dietitianOpensDietitianPanel() {
        assertLogin(RoleEnum.DIETITIAN, "/panel/dietitian_dashboard.xhtml");
    }

    private void assertRejected(String name, String password) {
        credentials(name, password, RoleEnum.PATIENT);
        when(users.login(name, password, "PATIENT")).thenReturn(null);

        assertNull(bean.login());
        verify(users).login(name, password, "PATIENT");
        assertFalse(session.containsKey("user"));
        assertNull(bean.getLoggedInUser());
        ArgumentCaptor<FacesMessage> message = ArgumentCaptor.forClass(FacesMessage.class);
        verify(faces).addMessage(isNull(), message.capture());
        assertEquals(FacesMessage.SEVERITY_ERROR, message.getValue().getSeverity());
    }

    @Test
    void wrongPasswordShowsError() {
        assertRejected("demo", "wrong-pass");
    }

    @Test
    void unknownUserShowsError() {
        assertRejected("unknown", "test-pass");
    }

    @Test
    void logoutInvalidatesSessionAndClearsCachedUser() {
        User user = new User();
        session.put("user", user);
        assertSame(user, bean.getLoggedInUser());
        doAnswer(call -> {
            session.clear();
            return null;
        }).when(external).invalidateSession();

        assertEquals("/auth/login.xhtml?faces-redirect=true", bean.logout());
        verify(external).invalidateSession();
        assertNull(bean.getLoggedInUser());
    }
}
