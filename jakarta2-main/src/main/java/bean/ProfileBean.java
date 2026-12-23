package bean;

import entity.User;
import facadeLocal.UserFacadeLocal;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

@Named("profileBean")
@ViewScoped
public class ProfileBean implements Serializable {

    @EJB
    private UserFacadeLocal userFacade;

    private String height;
    private String weight;
    private String phone;
    private String email;
    private String gender;
    private String newPassword;
    private String healthInfo;

    private User getCurrentUser() {
        return (User) FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user");
    }

    @PostConstruct
    public void init() {
        load();
    }

    public void load() {
        User k = getCurrentUser();
        if (k == null) return;

        // Veritabanından en güncel halini tekrar çekmek her zaman daha güvenlidir
        User currentUser = userFacade.find(k.getId());

        this.height = currentUser.getHeight();
        this.weight = currentUser.getWeight();
        this.phone = currentUser.getPhone();
        this.email = currentUser.getEmail();
        this.gender = currentUser.getGender();
        this.healthInfo = currentUser.getHealthInfo();
        this.newPassword = "";
    }

    public String update() {
        User k = getCurrentUser();
        if (k == null) return null;

        // Formdan gelen verileri session'daki nesneye set et
        k.setHeight(height);
        k.setWeight(weight);
        k.setPhone(phone);
        k.setEmail(email);
        k.setGender(gender);
        k.setHealthInfo(healthInfo);

        if (newPassword != null && !newPassword.trim().isEmpty()) {
            k.setPassword(newPassword.trim());
        }

        userFacade.edit(k);

        // Oturumdaki nesneyi de güncelleyelim ki her yerde güncel veri görünsün
        FacesContext.getCurrentInstance().getExternalContext().getSessionMap().put("user", k);

        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Başarılı", "Profiliniz güncellendi."));

        load(); // Ekranı tazele
        return null;
    }

    // Getter ve Setter metotları
    public String getHeight() { return height; }
    public void setHeight(String height) { this.height = height; }
    public String getWeight() { return weight; }
    public void setWeight(String weight) { this.weight = weight; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getHealthInfo() { return healthInfo; }
    public void setHealthInfo(String healthInfo) { this.healthInfo = healthInfo; }
}


