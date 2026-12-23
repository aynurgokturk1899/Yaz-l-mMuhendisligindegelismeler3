package bean;

import entity.User;
import enums.RoleEnum;
import jakarta.faces.context.FacesContext;
import jakarta.faces.application.FacesMessage;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import facadeLocal.UserFacadeLocal;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationBeanTest {
    @Mock UserFacadeLocal service;
    @InjectMocks RegistrationBean bean;

    @Test
    void duplicateRegistrationShowsErrorWithoutWriting() {
        User user = bean.getNewUser();
        user.setUsername("demo");
        user.setTcNo("test-id");
        user.setPhone("test-phone");
        when(service.userExists("demo", "test-id", "test-phone")).thenReturn(true);
        try (MockedStatic<FacesContext> current = mockStatic(FacesContext.class)) {
            FacesContext faces = mock(FacesContext.class);
            current.when(FacesContext::getCurrentInstance).thenReturn(faces);
            assertNull(bean.register());
            verify(faces).addMessage(isNull(), argThat(message ->
                    FacesMessage.SEVERITY_ERROR.equals(message.getSeverity())));
        }
        verify(service).userExists("demo", "test-id", "test-phone");
        verifyNoMoreInteractions(service);
    }

    @Test
    void newPatientConnectsToBothSelectedSpecialists() {
        bean.init();
        User patient = bean.getNewUser();
        assertEquals(RoleEnum.PATIENT, patient.getRole());
        bean.setSelectedDoctorId(2L);
        bean.setSelectedDietitianId(3L);
        doAnswer(call -> {
            patient.setId(8L);
            return null;
        }).when(service).create(patient);

        assertEquals("login?faces-redirect=true", bean.register());
        verify(service).createConnection(8L, 2L);
        verify(service).createConnection(8L, 3L);
    }

    @Test
    void doctorRegistrationIgnoresPatientSelections() {
        User doctor = bean.getNewUser();
        doctor.setRole(RoleEnum.DOCTOR);
        bean.setSelectedDoctorId(2L);
        bean.setSelectedDietitianId(3L);

        assertEquals("login?faces-redirect=true", bean.register());
        verify(service).create(doctor);
        verify(service, never()).createConnection(any(), any());
    }
}
