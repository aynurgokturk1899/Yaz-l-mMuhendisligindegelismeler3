package bean;

import entity.User;
import enums.RoleEnum;
import facadeLocal.UserFacadeLocal;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Named("doctorBean")
@ViewScoped
public class DoctorBean implements Serializable {

    @EJB
    private UserFacadeLocal userFacade;

    private List<User> myPatients;
    private List<User> pendingApprovals;
    private int pendingApprovalCount;

    @PostConstruct
    public void init() {
        refreshData();
    }

    public void refreshData() {
        // LoginBean'e bağımlılığı kaldırdık, Session'dan doğrudan alıyoruz
        User k = (User) FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user");

        if (k != null && RoleEnum.DOCTOR.equals(k.getRole())) {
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
        // Onay işlemi için de yine session'dan güncel kullanıcıyı alıyoruz
        User k = (User) FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user");

        if (k != null && RoleEnum.DOCTOR.equals(k.getRole())) {
            userFacade.approvePatient(k.getId(), patientId);
            refreshData(); // Verileri güncelleyerek listeyi tazeliyoruz
        }
    }

    public List<User> getMyPatients() { return myPatients; }
    public List<User> getPendingApprovals() { return pendingApprovals; }
    public int getPendingApprovalCount() { return pendingApprovalCount; }
}


