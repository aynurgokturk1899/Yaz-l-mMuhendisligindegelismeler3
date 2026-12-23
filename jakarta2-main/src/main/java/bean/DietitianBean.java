package bean;

import entity.User;
import enums.RoleEnum;
import facadeLocal.UserFacadeLocal;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Named("dietitianBean")
@ViewScoped
public class DietitianBean implements Serializable {

    @EJB
    private UserFacadeLocal userFacade;

    @Inject
    private LoginBean loginBean;

    private List<User> myPatients;
    private List<User> pendingApprovals;
    private int pendingApprovalCount;

    @PostConstruct
    public void init() {
        load();
    }

    public void load() {
        User k = (User) jakarta.faces.context.FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user");

        if (k != null && RoleEnum.DIETITIAN.equals(k.getRole())) {
            myPatients = userFacade.getDoctorPatients(k.getId());
            pendingApprovals = userFacade.getPendingPatients(k.getId());
            pendingApprovalCount = pendingApprovals != null ? pendingApprovals.size() : 0;
        } else {
            myPatients = new ArrayList<>();
            pendingApprovals = new ArrayList<>();
            pendingApprovalCount = 0;
        }
    }

    public void approve(Long patientId) {
        User k = loginBean.getLoggedInUser();
        if (k != null && RoleEnum.DIETITIAN.equals(k.getRole())) {
            userFacade.approvePatient(k.getId(), patientId);
            load();
        }
    }

    public List<User> getMyPatients() { return myPatients; }
    public List<User> getPendingApprovals() { return pendingApprovals; }
    public int getPendingApprovalCount() { return pendingApprovalCount; }
}


