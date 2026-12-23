package bean;

import entity.User;
import entity.MealSchedule;
import enums.RoleEnum;
import facadeLocal.MealFacadeLocal;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

@Named("mealBean")
@ViewScoped
public class MealBean implements Serializable {

    @EJB
    private MealFacadeLocal mealFacade;

    private MealSchedule newMeal = new MealSchedule();
    private User selectedPatient;
    private List<MealSchedule> mealList = new ArrayList<>();

    private User getCurrentUser() {
        return (User) FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user");
    }

    @PostConstruct
    public void init() {
        User k = getCurrentUser();
        if (k != null && RoleEnum.PATIENT.equals(k.getRole())) {
            this.mealList = mealFacade.getAllPatientMeals(k.getId());
        }
    }

    public void cancelEdit() {
        newMeal = new MealSchedule();
    }

    public void beginEdit(MealSchedule row) {
        if (selectedPatient == null || !selectedPatient.getId().equals(row.getPatient().getId())) return;
        cancelEdit();
        newMeal.setId(row.getId());
        newMeal.setPatient(row.getPatient());
        newMeal.setDietitian(row.getDietitian());
        newMeal.setDay(row.getDay());
        newMeal.setMealName(row.getMealName());
        newMeal.setPortion(row.getPortion());
    }

    public void prepare(User patient) {
        cancelEdit();
        this.selectedPatient = patient;
        this.mealList = mealFacade.getAllPatientMeals(patient.getId());
    }

    public void save() {
        User dietitian = getCurrentUser();
        if (selectedPatient != null && dietitian != null && dietitian.getRole() == RoleEnum.DIETITIAN) {
            boolean editing = newMeal.getId() != null;
            if (editing) {
                if (!selectedPatient.getId().equals(newMeal.getPatient().getId())) return;
                mealFacade.updateMeal(newMeal);
            } else {
                newMeal.setPatient(selectedPatient);
                newMeal.setDietitian(dietitian);
                mealFacade.addMeal(newMeal);
            }

            this.mealList = mealFacade.getAllPatientMeals(selectedPatient.getId());
            this.newMeal = new MealSchedule();

            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Başarılı", editing ? "Öğün güncellendi." : "Yemek planı eklendi."));
        }
    }

    public void update(MealSchedule meal) {
        try {
            mealFacade.updateMeal(meal);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Başarılı", "Öğün güncellendi."));
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Hata", "Güncelleme başarısız: " + e.getMessage()));
        }
    }

    public void delete(MealSchedule meal) {
        mealFacade.deleteMeal(meal.getId());
        if (meal.getId().equals(newMeal.getId())) cancelEdit();
        if (selectedPatient != null) {
            mealList = mealFacade.getAllPatientMeals(selectedPatient.getId());
        }
    }

    public List<MealSchedule> getTodayMeals() {
        User k = getCurrentUser();
        if (k != null && RoleEnum.PATIENT.equals(k.getRole())) {
            return mealFacade.getDailyMeals(k.getId(), getTodayName());
        }
        return new ArrayList<>();
    }

    private List<MealSchedule> getMealsByDay(String day) {
        User k = getCurrentUser();
        Long id = (selectedPatient != null) ? selectedPatient.getId() : (k != null ? k.getId() : null);
        if (id != null) return mealFacade.getDailyMeals(id, day);
        return new ArrayList<>();
    }

    public String getTodayName() {
        String[] days = {"Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"};
        Calendar cal = Calendar.getInstance();
        return days[cal.get(Calendar.DAY_OF_WEEK) - 1];
    }

    public List<MealSchedule> getMondayMeals()    { return getMealsByDay("Pazartesi"); }
    public List<MealSchedule> getTuesdayMeals()   { return getMealsByDay("Salı"); }
    public List<MealSchedule> getWednesdayMeals() { return getMealsByDay("Çarşamba"); }
    public List<MealSchedule> getThursdayMeals()  { return getMealsByDay("Perşembe"); }
    public List<MealSchedule> getFridayMeals()    { return getMealsByDay("Cuma"); }
    public List<MealSchedule> getSaturdayMeals()  { return getMealsByDay("Cumartesi"); }
    public List<MealSchedule> getSundayMeals()    { return getMealsByDay("Pazar"); }

    public MealSchedule getNewMeal() { return newMeal; }
    public void setNewMeal(MealSchedule newMeal) { this.newMeal = newMeal; }
    public User getSelectedPatient() { return selectedPatient; }
    public void setSelectedPatient(User selectedPatient) { this.selectedPatient = selectedPatient; }
    public List<MealSchedule> getMealList() { return mealList; }
    public void setMealList(List<MealSchedule> mealList) { this.mealList = mealList; }
}


