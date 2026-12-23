package bean;

import entity.MedicationSchedule;
import entity.User;
import enums.RoleEnum;
import facadeLocal.MedicationFacadeLocal;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Named("medicationBean")
@ViewScoped
public class MedicationBean implements Serializable {

    @EJB
    private MedicationFacadeLocal medicationFacade;
    @Inject
    private LoginBean loginBean;

    private MedicationSchedule newMedication = new MedicationSchedule();
    private User selectedPatient;
    private List<MedicationSchedule> medicationList = new ArrayList<>();

    @PostConstruct
    public void init() {
        User k = (User) FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("user");
        if (k != null && RoleEnum.PATIENT.equals(k.getRole())) {
            medicationList = medicationFacade.getAllPatientMedications(k.getId());
        }
    }

    // save ve delete metotlarında da artık 'doctor' bilgisi için session'ı kullan
    public void save() {
        User doctor = (User) FacesContext.getCurrentInstance().getExternalContext().getSessionMap().get("user");
        if (selectedPatient != null && doctor != null && doctor.getRole() == RoleEnum.DOCTOR) {
            boolean editing = newMedication.getId() != null;
            if (editing) {
                if (!selectedPatient.getId().equals(newMedication.getPatient().getId())) return;
                medicationFacade.updateMedication(newMedication);
            } else {
                newMedication.setPatient(selectedPatient);
                newMedication.setDoctor(doctor);
                medicationFacade.addMedication(newMedication);
            }
            medicationList = medicationFacade.getAllPatientMedications(selectedPatient.getId());
            newMedication = new MedicationSchedule();
            FacesContext.getCurrentInstance().addMessage(null, new FacesMessage("Başarılı", editing ? "İlaç güncellendi." : "İlaç eklendi."));
        }
    }

    public void cancelEdit() {
        newMedication = new MedicationSchedule();
    }

    public void beginEdit(MedicationSchedule row) {
        if (selectedPatient == null || !selectedPatient.getId().equals(row.getPatient().getId())) return;
        cancelEdit();
        newMedication.setId(row.getId());
        newMedication.setPatient(row.getPatient());
        newMedication.setDoctor(row.getDoctor());
        newMedication.setDay(row.getDay());
        newMedication.setMedicationName(row.getMedicationName());
        newMedication.setDosage(row.getDosage());
        newMedication.setPeriod(row.getPeriod());
        newMedication.setStartDate(row.getStartDate());
        newMedication.setEndDate(row.getEndDate());
    }

    public void prepare(User patient) {
        cancelEdit();
        this.selectedPatient = patient;
        this.medicationList = medicationFacade.getAllPatientMedications(patient.getId());
    }



    public void delete(MedicationSchedule medication) {
        medicationFacade.deleteMedication(medication.getId());
        if (medication.getId().equals(newMedication.getId())) cancelEdit();
        if (selectedPatient != null) {
            medicationList = medicationFacade.getAllPatientMedications(selectedPatient.getId());
        }
    }
    public List<MedicationSchedule> getTodayMedications() {
        User k = loginBean.getLoggedInUser();
        if (k != null && RoleEnum.PATIENT.equals(k.getRole())) {
            String today = getTodayName();
            return medicationFacade.getDailyMedications(k.getId(), today);
        }
        return new java.util.ArrayList<>();
    }

    private String getTodayName() {
        String[] days = {"Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"};
        java.util.Calendar cal = java.util.Calendar.getInstance();
        return days[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1];
    }
    private List<MedicationSchedule> getMedicationsByDay(String day) {
        User k = loginBean.getLoggedInUser();
        if (k != null) return medicationFacade.getDailyMedications(k.getId(), day);
        return new java.util.ArrayList<>();
    }

    public List<MedicationSchedule> getMondayMedications()    { return getMedicationsByDay("Pazartesi"); }
    public List<MedicationSchedule> getTuesdayMedications()   { return getMedicationsByDay("Salı"); }
    public List<MedicationSchedule> getWednesdayMedications() { return getMedicationsByDay("Çarşamba"); }
    public List<MedicationSchedule> getThursdayMedications()  { return getMedicationsByDay("Perşembe"); }
    public List<MedicationSchedule> getFridayMedications()    { return getMedicationsByDay("Cuma"); }
    public List<MedicationSchedule> getSaturdayMedications()  { return getMedicationsByDay("Cumartesi"); }
    public List<MedicationSchedule> getSundayMedications()    { return getMedicationsByDay("Pazar"); }
    public List<MedicationSchedule> getDailyRecurringMedications() { return getMedicationsByDay("Her Gün"); }
    public MedicationSchedule getNewMedication() { return newMedication; }
    public void setNewMedication(MedicationSchedule newMedication) { this.newMedication = newMedication; }
    public User getSelectedPatient() { return selectedPatient; }
    public void setSelectedPatient(User selectedPatient) { this.selectedPatient = selectedPatient; }
    public List<MedicationSchedule> getMedicationList() { return medicationList; }
    public void setMedicationList(List<MedicationSchedule> medicationList) { this.medicationList = medicationList; }
}


