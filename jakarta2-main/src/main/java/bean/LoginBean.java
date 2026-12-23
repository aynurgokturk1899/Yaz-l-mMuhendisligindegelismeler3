package bean;

import entity.User;
import enums.RoleEnum;
import facadeLocal.UserFacadeLocal;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import java.io.Serializable;

@Named("loginBean")
@RequestScoped
public class LoginBean implements Serializable {

    @EJB
    private UserFacadeLocal userFacade;

    // Diğer Bean'lere olan enjeksiyonları kaldırdık (Döngüsel bağımlılığı önlemek için)

    private String username;
    private String password;
    private String selectedRole;
    private User loggedInUser;

    public String login() {
        User k = userFacade.login(username, password, selectedRole);

        if (k != null) {
            this.loggedInUser = k;
            // Oturuma kullanıcıyı kaydediyoruz
            FacesContext.getCurrentInstance().getExternalContext().getSessionMap().put("user", k);

            RoleEnum userRole = k.getRole();

            if (RoleEnum.PATIENT.equals(userRole)) {
                return "/app/dashboard.xhtml?faces-redirect=true";
            }
            if (RoleEnum.DOCTOR.equals(userRole)) {
                return "/panel/doctor_dashboard.xhtml?faces-redirect=true";
            }
            if (RoleEnum.DIETITIAN.equals(userRole)) {
                return "/panel/dietitian_dashboard.xhtml?faces-redirect=true";
            }
        }

        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Hata", "Giriş başarısız!"));
        return null;
    }

    public String logout() {
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        this.loggedInUser = null;
        return "/auth/login.xhtml?faces-redirect=true";
    }

    // Artık bu metot diğer Bean'leri enjekte etmiyor.
    // Eğer onay listesini güncellemen gerekiyorsa, bunu ilgili sayfalardaki
    // aksiyon metotları içinde doğrudan ilgili Bean'i çağırarak yapmalısın.

    public User getLoggedInUser() {
        if (this.loggedInUser == null) {
            this.loggedInUser = (User) FacesContext.getCurrentInstance()
                    .getExternalContext().getSessionMap().get("user");
        }
        return loggedInUser;
    }

    public void setLoggedInUser(User loggedInUser) {
        this.loggedInUser = loggedInUser;
    }

    // Getter & Setter metodları...
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getSelectedRole() { return selectedRole; }
    public void setSelectedRole(String selectedRole) { this.selectedRole = selectedRole; }
}


