package facadeLocal;

import entity.MealSchedule;
import jakarta.ejb.Local;

import java.util.List;
@Local
public interface MealFacadeLocal {
    void addMeal(MealSchedule meal);
    void deleteMeal(Long mealId);
    void updateMeal(MealSchedule meal);
    List<MealSchedule> getAllPatientMeals(Long patientId);
    List<MealSchedule> getDailyMeals(Long patientId, String day);
}


