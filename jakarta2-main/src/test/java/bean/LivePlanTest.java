package bean;

import entity.*;
import enums.RoleEnum;
import facadeLocal.*;
import jakarta.servlet.http.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class LivePlanTest {
    private User patient(long id) {
        User u = new User();
        u.setId(id);
        u.setRole(RoleEnum.PATIENT);
        return u;
    }

    @Test void separateDraftsPreserveOriginalRows() {
        User p = patient(9L);
        MealBean meals = new MealBean();
        meals.setSelectedPatient(p);
        MealSchedule meal = new MealSchedule();
        meal.setPatient(p);
        meal.setId(3L);
        meal.setPortion("A");
        meals.beginEdit(meal);
        meals.getNewMeal().setPortion("B");
        assertEquals("A", meal.getPortion());
        assertEquals(3L, meals.getNewMeal().getId());
        meals.cancelEdit();
        assertNull(meals.getNewMeal().getId());

        MedicationBean meds = new MedicationBean();
        meds.setSelectedPatient(p);
        MedicationSchedule med = new MedicationSchedule();
        med.setPatient(p);
        med.setId(5L);
        med.setDosage("A");
        meds.beginEdit(med);
        meds.getNewMedication().setDosage("B");
        assertEquals("A", med.getDosage());
        assertEquals(5L, meds.getNewMedication().getId());
        meds.cancelEdit();
        meds.setSelectedPatient(patient(10L));
        meds.beginEdit(med);
        assertNull(meds.getNewMedication().getId());
    }

    @Test void newRequestFetchesUpdatedPlanForSessionPatient() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(patient(4));
        MealFacadeLocal meals = mock(MealFacadeLocal.class);
        MedicationFacadeLocal medications = mock(MedicationFacadeLocal.class);
        MealSchedule meal = new MealSchedule();
        meal.setDay("Cuma");
        MedicationSchedule med = new MedicationSchedule();
        med.setDay("Her Gün");
        when(meals.getAllPatientMeals(4L)).thenReturn(List.of()).thenReturn(List.of(meal));
        when(medications.getAllPatientMedications(4L)).thenReturn(List.of(med)).thenReturn(List.of());
        for (int n=0;n<2;n++) {
            LivePlan plan = new LivePlan();
            plan.request = request;
            plan.mealFacade = meals;
            plan.medicationFacade = medications;
            assertEquals(n, plan.meals("Cuma").size());
            assertEquals(1-n, plan.today("Cuma").size());
            assertTrue(plan.medications("Cuma").isEmpty());
            assertTrue(plan.meals("Pazar").isEmpty());
        }
        verify(meals,times(2)).getAllPatientMeals(4L);
        verify(medications,times(2)).getAllPatientMedications(4L);
        User doctor = patient(4);
        doctor.setRole(RoleEnum.DOCTOR);
        when(session.getAttribute("user")).thenReturn(doctor);
        LivePlan denied = new LivePlan();
        denied.request = request;
        assertThrows(IllegalStateException.class, denied::getPatientId);
    }
}
