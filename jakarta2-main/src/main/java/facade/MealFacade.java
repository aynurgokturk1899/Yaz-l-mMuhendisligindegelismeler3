package facade;

import entity.MealSchedule;
import facadeLocal.MealFacadeLocal;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import java.util.List;

@Stateless
public class MealFacade extends AbstractFacade<MealSchedule> implements MealFacadeLocal {

    @Override
    protected EntityManager getEntityManager() {
        return super.getEntityManager();
    }

    @jakarta.inject.Inject
    jakarta.enterprise.event.Event<PlanChanged> changes;

    private void notifyPatient(MealSchedule row) {
        changes.fire(new PlanChanged(row.getPatient().getId(), "meal"));
    }

    public MealFacade() {
        super(MealSchedule.class);
    }

    @Override
    public void addMeal(MealSchedule meal) {
        create(meal);
        notifyPatient(meal);
    }

    @Override
    public void deleteMeal(Long mealId) {
        MealSchedule y = find(mealId);
        if (y != null) {
            remove(y);
            notifyPatient(y);
        }
    }

    @Override
    public void updateMeal(MealSchedule meal) {
        edit(meal);
        notifyPatient(meal);
    }

    @Override
    public List<MealSchedule> getAllPatientMeals(Long patientId) {
        return getEntityManager().createQuery(
                        "SELECT y FROM MealSchedule y WHERE y.patient.id = :hId ORDER BY y.id DESC",
                        MealSchedule.class)
                .setParameter("hId", patientId)
                .getResultList();
    }

    @Override
    public List<MealSchedule> getDailyMeals(Long patientId, String day) {
        return getEntityManager().createQuery(
                        "SELECT y FROM MealSchedule y WHERE y.patient.id = :hId AND y.day = :day",
                        MealSchedule.class)
                .setParameter("hId", patientId)
                .setParameter("day", day)
                .getResultList();
    }
}


