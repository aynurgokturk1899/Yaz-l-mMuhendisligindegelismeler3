package bean;

import entity.User;
import enums.RoleEnum;
import facadeLocal.UserFacadeLocal;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.List;

@Named("registrationBean")
@ViewScoped
public class RegistrationBean implements Serializable {

    @EJB
    private UserFacadeLocal userFacade;

    private User newUser = new User();
    private List<User> doctors;
    private List<User> dietitians;
    private Long selectedDoctorId;
    private Long selectedDietitianId;

    @PostConstruct
    public void init() {
        // Bu kısımlar veritabanı sorgusu olduğu için kalmalı
        doctors = userFacade.findByRole(RoleEnum.DOCTOR);
        dietitians = userFacade.findByRole(RoleEnum.DIETITIAN);

        if (newUser.getRole() == null) {
            newUser.setRole(RoleEnum.PATIENT);
        }
    }

    public String register() {
        try {
            boolean varMi = userFacade.userExists(
                    newUser.getUsername(),
                    newUser.getTcNo(),
                    newUser.getPhone()
            );

            if (varMi) {
                FacesContext.getCurrentInstance().addMessage(null,
                        new FacesMessage(FacesMessage.SEVERITY_ERROR,
                                "Hata: Kullanıcı adı, TC No veya Telefon numarası zaten kayıtlı!", ""));
                return null;
            }

            userFacade.create(newUser);

            if (RoleEnum.PATIENT.equals(newUser.getRole())) {
                if (selectedDoctorId != null && selectedDoctorId > 0) {
                    userFacade.createConnection(newUser.getId(), selectedDoctorId);
                }
                if (selectedDietitianId != null && selectedDietitianId > 0) {
                    userFacade.createConnection(newUser.getId(), selectedDietitianId);
                }
            }

            return "login?faces-redirect=true";

        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Kayıt sırasında teknik bir hata oluştu.", ""));
            return null;
        }
    }

    public User getNewUser() { return newUser; }
    public void setNewUser(User newUser) { this.newUser = newUser; }
    public List<User> getDoctors() { return doctors; }
    public void setDoctors(List<User> doctors) { this.doctors = doctors; }
    public List<User> getDietitians() { return dietitians; }
    public void setDietitians(List<User> dietitians) { this.dietitians = dietitians; }
    public Long getSelectedDoctorId() { return selectedDoctorId; }
    public void setSelectedDoctorId(Long selectedDoctorId) { this.selectedDoctorId = selectedDoctorId; }
    public Long getSelectedDietitianId() { return selectedDietitianId; }
    public void setSelectedDietitianId(Long selectedDietitianId) { this.selectedDietitianId = selectedDietitianId; }
}


