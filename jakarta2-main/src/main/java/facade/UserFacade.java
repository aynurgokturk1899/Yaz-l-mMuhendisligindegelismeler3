package facade;

import entity.User;
import entity.MedicationSchedule;
import entity.MealSchedule;
import enums.RoleEnum;
import facadeLocal.UserFacadeLocal;
import jakarta.ejb.Stateless;
import java.util.List;

@Stateless
public class UserFacade extends AbstractFacade<User> implements UserFacadeLocal {

    public UserFacade() {
        super(User.class);
    }

    @Override
    public User login(String identity, String password, String role) {
        try {
            RoleEnum roleEnum = RoleEnum.valueOf(role);
            return getEntityManager().createQuery(
                            "SELECT u FROM User u WHERE (u.username = :identity OR u.tcNo = :identity) " +
                                    "AND u.password = :password AND u.role = :role", User.class)
                    .setParameter("identity", identity)
                    .setParameter("password", password)
                    .setParameter("role", roleEnum)
                    .getSingleResult();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public boolean userExists(String username, String tc, String phone) {
        try {
            Long count = getEntityManager().createQuery(
                            "SELECT COUNT(u) FROM User u WHERE u.username = :username OR u.tcNo = :tc OR u.phone = :phone", Long.class)
                    .setParameter("username", username).setParameter("tc", tc).setParameter("phone", phone).getSingleResult();
            return count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public List<User> findByRole(RoleEnum role) {
        return getEntityManager().createQuery("SELECT u FROM User u WHERE u.role = :role", User.class)
                .setParameter("role", role).getResultList();
    }

    @Override
    public List<User> findByRoleEnum(RoleEnum role) {
        return getEntityManager().createQuery("SELECT u FROM User u WHERE u.role = :role", User.class)
                .setParameter("role", role).getResultList();
    }

    @Override
    public void createConnection(Long patientId, Long clinicianId) {
        getEntityManager().createNativeQuery("INSERT INTO patient_connection (patient_id, clinician_id, approved) VALUES (?, ?, false)")
                .setParameter(1, patientId).setParameter(2, clinicianId).executeUpdate();
    }

    @Override
    public User getAssignedClinician(Long patientId, RoleEnum role) {
        try {
            String sql = "SELECT u.* FROM users u JOIN patient_connection pc ON u.id = pc.clinician_id " +
                    "WHERE pc.patient_id = ? AND pc.approved = true AND u.role = ?";
            return (User) getEntityManager().createNativeQuery(sql, User.class)
                    .setParameter(1, patientId)
                    .setParameter(2, role.name())
                    .getSingleResult();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<User> getDoctorPatients(Long clinicianId) {
        String sql = "SELECT u.* FROM users u JOIN patient_connection pc ON u.id = pc.patient_id " +
                "WHERE pc.clinician_id = ? AND pc.approved = true";
        return (List<User>) getEntityManager().createNativeQuery(sql, User.class)
                .setParameter(1, clinicianId).getResultList();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<User> getPendingPatients(Long clinicianId) {
        String sql = "SELECT u.* FROM users u JOIN patient_connection pc ON u.id = pc.patient_id " +
                "WHERE pc.clinician_id = ? AND pc.approved = false";
        return (List<User>) getEntityManager().createNativeQuery(sql, User.class)
                .setParameter(1, clinicianId).getResultList();
    }

    @Override
    public void approvePatient(Long clinicianId, Long patientId) {
        getEntityManager().createNativeQuery("UPDATE patient_connection SET approved = true WHERE patient_id = ? AND clinician_id = ?")
                .setParameter(1, patientId).setParameter(2, clinicianId).executeUpdate();
    }


    @Override
    public List<MealSchedule> getDailyMeals(Long patientId, String day) {
        return getEntityManager().createQuery("SELECT y FROM MealSchedule y WHERE y.patient.id = :hId AND y.day = :day", MealSchedule.class)
                .setParameter("hId", patientId).setParameter("day", day).getResultList();
    }

    @Override
    public List<MedicationSchedule> getDailyMedications(Long patientId, String day) {
        return getEntityManager().createQuery("SELECT i FROM MedicationSchedule i WHERE i.patient.id = :hId AND i.day = :day", MedicationSchedule.class)
                .setParameter("hId", patientId).setParameter("day", day).getResultList();
    }
}


