package bean;

import entity.User;
import entity.MedicationSchedule;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import facadeLocal.MedicationFacadeLocal;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicationPlanBeanTest {
    @Mock MedicationFacadeLocal service;
    @InjectMocks MedicationPlanBean bean;

    @Test
    void mondayIncludesOnlyMatchingDaysIgnoringCase() {
        MedicationSchedule monday = new MedicationSchedule();
        monday.setDay("pazartesi");
        MedicationSchedule friday = new MedicationSchedule();
        friday.setDay("Cuma");
        bean.setMedicationList(List.of(friday, new MedicationSchedule(), monday));

        List<MedicationSchedule> result = bean.getMondayMedications();
        assertEquals(1, result.size());
        assertSame(monday, result.get(0));
        assertTrue(bean.getSundayMedications().isEmpty());
    }

    @Test
    void missingScheduleProducesEmptyList() {
        bean.setMedicationList(null);
        assertTrue(bean.getMondayMedications().isEmpty());
    }

    @Test
    void loadingPatientFetchesTheirSchedule() {
        User patient = new User();
        patient.setId(9L);
        MedicationSchedule entry = new MedicationSchedule();
        when(service.getAllPatientMedications(9L)).thenReturn(List.of(entry));

        bean.loadPatient(patient);
        assertSame(patient, bean.getSelectedPatient());
        assertSame(entry, bean.getMedicationList().get(0));
    }
}
