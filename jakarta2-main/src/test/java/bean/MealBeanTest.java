package bean;

import entity.User;
import entity.MealSchedule;
import enums.RoleEnum;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ExternalContext;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import facadeLocal.MealFacadeLocal;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MealBeanTest {
    @Mock MealFacadeLocal service;
    @InjectMocks MealBean bean;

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
    void saveLinksMealToPatientAndDietitianAndResetsForm() {
        user.setRole(RoleEnum.DIETITIAN);
        User patient = new User();
        patient.setId(9L);
        bean.setSelectedPatient(patient);
        MealSchedule meal = bean.getNewMeal();
        when(service.getAllPatientMeals(9L)).thenReturn(List.of(meal));

        bean.save();
        verify(service).addMeal(same(meal));
        assertSame(patient, meal.getPatient());
        assertSame(user, meal.getDietitian());
        assertSame(meal, bean.getMealList().get(0));
        assertNotSame(meal, bean.getNewMeal());
    }

    @Test
    void noPatientMeansNoWrite() {
        bean.save();
        verifyNoInteractions(service);
    }

    @Test
    void selectedPatientTakesPriorityOverSignedInUser() {
        User patient = new User();
        patient.setId(9L);
        bean.setSelectedPatient(patient);
        MealSchedule meal = new MealSchedule();
        when(service.getDailyMeals(9L, "Cuma")).thenReturn(List.of(meal));

        assertSame(meal, bean.getFridayMeals().get(0));
    }
    @Test
    void editingUpdatesInsteadOfInserting() {
        user.setRole(RoleEnum.DIETITIAN);
        User patient = new User();
        patient.setId(9L);
        bean.setSelectedPatient(patient);
        MealSchedule meal = new MealSchedule();
        meal.setId(4L);
        meal.setPatient(patient);
        meal.setDietitian(user);
        bean.beginEdit(meal);
        MealSchedule draft = bean.getNewMeal();
        bean.save();
        verify(service).updateMeal(same(draft));
        verify(service, never()).addMeal(any());
        assertNull(bean.getNewMeal().getId());
    }}
