package bean;

import entity.MealSchedule;
import entity.MedicationSchedule;
import entity.User;
import enums.RoleEnum;
import facadeLocal.MealFacadeLocal;
import facadeLocal.MedicationFacadeLocal;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.inject.Inject;
import java.util.List;
import java.util.stream.Collectors;

@Named
@RequestScoped
public class LivePlan {
    @Inject HttpServletRequest request;
    @EJB MealFacadeLocal mealFacade;
    @EJB MedicationFacadeLocal medicationFacade;
    private List<MealSchedule> meals;
    private List<MedicationSchedule> medications;

    public String getToken() {
        return facade.PlanSocket.token(request.getSession());
    }

    public Long getPatientId() {
        User user = (User) request.getSession().getAttribute("user");
        if (user == null || user.getRole() != RoleEnum.PATIENT || user.getId() == null)
            throw new IllegalStateException("Hasta oturumu gerekli");
        return user.getId();
    }

    public List<MealSchedule> meals(String day) {
        if (meals == null) meals = mealFacade.getAllPatientMeals(getPatientId());
        return meals.stream().filter(m -> day.equals(m.getDay())).collect(Collectors.toList());
    }

    public List<MedicationSchedule> medications(String day) {
        if (medications == null) medications = medicationFacade.getAllPatientMedications(getPatientId());
        return medications.stream().filter(m -> day.equals(m.getDay())).collect(Collectors.toList());
    }

    public List<MedicationSchedule> today(String day) {
        List<MedicationSchedule> result = medications(day);
        result.addAll(medications("Her Gün"));
        return result;
    }
}
