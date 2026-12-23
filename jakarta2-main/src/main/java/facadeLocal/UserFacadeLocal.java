package facadeLocal;

import entity.MedicationSchedule;
import entity.User;
import entity.MealSchedule;
import enums.RoleEnum;
import jakarta.ejb.Local;
import java.util.List;

@Local
public interface UserFacadeLocal {
    void create(User user);
    void edit(User user);
    void remove(User user);
    User find(Object id);

    User login(String identity, String password, String role);
    boolean userExists(String username, String tc, String phone);
    List<User> findByRole(RoleEnum role);
    List<User> findByRoleEnum(RoleEnum role);

    void createConnection(Long patientId, Long clinicianId);
    User getAssignedClinician(Long patientId, RoleEnum role);
    List<User> getDoctorPatients(Long clinicianId);
    List<User> getPendingPatients(Long clinicianId);
    void approvePatient(Long clinicianId, Long patientId);

    List<MealSchedule> getDailyMeals(Long patientId, String day);
    List<MedicationSchedule> getDailyMedications(Long patientId, String day);
}


