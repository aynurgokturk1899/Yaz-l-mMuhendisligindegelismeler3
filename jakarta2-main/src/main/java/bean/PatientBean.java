package bean;

import entity.*;
import enums.RoleEnum;
import facadeLocal.UserFacadeLocal;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

@Named("patientBean")
@ViewScoped
public class PatientBean implements Serializable {

    @EJB
    private UserFacadeLocal userFacade;

    @Inject
    private LoginBean loginBean;

    private List<MedicationSchedule> dailyMedications;
    private List<MealSchedule> dailyMeals;
    private User assignedDoctor;
    private User assignedDietitian;


    @PostConstruct
    public void init() {
        // Session'dan kullanıcıyı doğrudan al
        User mevcut = (User) jakarta.faces.context.FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user"); // "user" anahtarını loginBean'de kullandığın anahtarla değiştir

        if (mevcut != null) {
            Long patientId = mevcut.getId();
            String today = LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.FULL, new Locale("tr", "TR"));

            // EJB metodlarının hata vermemesi için null kontroleü yap
            this.assignedDoctor = userFacade.getAssignedClinician(patientId, RoleEnum.DOCTOR);
            this.assignedDietitian = userFacade.getAssignedClinician(patientId, RoleEnum.DIETITIAN);
            this.dailyMedications = userFacade.getDailyMedications(patientId, today);
            this.dailyMeals = userFacade.getDailyMeals(patientId, today);
        } else {
            System.out.println("DEBUG: Kullanıcı oturumda bulunamadı!");
        }
    }

    public String getTodayName() {
        String[] days = {"Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"};
        java.util.Calendar cal = java.util.Calendar.getInstance();
        return days[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1];
    }

    public List<MedicationSchedule> getDailyMedications() { return dailyMedications; }
    public List<MealSchedule> getDailyMeals() { return dailyMeals; }
    public User getAssignedDoctor() { return assignedDoctor; }
    public User getAssignedDietitian() { return assignedDietitian; }
}


