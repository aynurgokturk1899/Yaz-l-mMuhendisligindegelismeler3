package facadeLocal;

import entity.MedicationSchedule;
import jakarta.ejb.Local;
import java.util.List;

@Local
public interface MedicationFacadeLocal {
    void addMedication(MedicationSchedule medication);
    void deleteMedication(Long medicationId);
    void updateMedication(MedicationSchedule medication);

    List<MedicationSchedule> findByPatientId(Integer patientId);
    List<MedicationSchedule> getAllPatientMedications(Long patientId);
    List<MedicationSchedule> getDailyMedications(Long patientId, String day);
}


