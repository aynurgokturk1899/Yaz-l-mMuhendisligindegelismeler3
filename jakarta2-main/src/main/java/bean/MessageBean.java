package bean;

import entity.Message;
import entity.User;
import enums.RoleEnum;
import facadeLocal.MessageFacadeLocal;
import facadeLocal.UserFacadeLocal;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import jakarta.faces.model.SelectItem;
import jakarta.faces.model.SelectItemGroup;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Named("messageBean")
@ViewScoped
public class MessageBean implements Serializable {

    @EJB
    private MessageFacadeLocal messageFacade;

    @EJB
    private UserFacadeLocal userFacade;

    private Long recipientId;
    private String messageContent;
    private User selectedRecipient;

    private User getCurrentUser() {
        return (User) FacesContext.getCurrentInstance()
                .getExternalContext().getSessionMap().get("user");
    }

    public String prepare(User recipient) {
        if (recipient != null) {
            this.selectedRecipient = recipient;
            this.recipientId = recipient.getId();
        }
        User k = getCurrentUser();
        String recipientParam = recipientId == null ? "" : "&recipientId=" + recipientId;
        if (k != null && RoleEnum.PATIENT.equals(k.getRole())) {
            return "send_message?faces-redirect=true" + recipientParam;
        }
        return "expert_message?faces-redirect=true" + recipientParam;
    }

    public void loadSelectedRecipient() {
        if (recipientId != null && selectedRecipient == null) {
            selectedRecipient = userFacade.find(recipientId);
        }
    }

    public String sendMessage() {
        User sender = getCurrentUser();

        if (messageContent == null || messageContent.trim().isEmpty() || recipientId == null) {
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_WARN, "Uyarı", "Lütfen tüm alanları doldurun!"));
            return null;
        }

        User recipient = userFacade.find(recipientId);

        if (sender != null && recipient != null) {
            Message newMessage = new Message();
            newMessage.setSender(sender);
            newMessage.setRecipient(recipient);
            newMessage.setContent(messageContent);
            newMessage.setSentAt(new Date());
            messageFacade.create(newMessage);

            this.messageContent = "";
            this.recipientId = null;
            this.selectedRecipient = null;

            FacesContext.getCurrentInstance().getExternalContext().getFlash().setKeepMessages(true);
            FacesContext.getCurrentInstance().addMessage(null,
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Başarılı", "Mesajınız gönderildi."));

            // Yönlendirme
            if (RoleEnum.PATIENT.equals(sender.getRole()))   return "dashboard?faces-redirect=true";
            if (RoleEnum.DOCTOR.equals(sender.getRole()))    return "doctor_dashboard?faces-redirect=true";
            if (RoleEnum.DIETITIAN.equals(sender.getRole())) return "dietitian_dashboard?faces-redirect=true";
        }
        return null;
    }

    public List<Message> getIncomingMessages() {
        User k = getCurrentUser();
        if (k != null) {
            return messageFacade.findByRecipient(k.getId());
        }
        return new ArrayList<>();
    }

    public List<SelectItem> getDoctorRecipientList() {
        User k = getCurrentUser();
        List<SelectItem> list = new ArrayList<>();
        if (k == null) return list;

        // DoctorBean'e bağımlı kalmadan doğrudan Facade üzerinden patientlarını çekiyoruz
        List<User> patients = userFacade.getDoctorPatients(k.getId());
        if (patients != null && !patients.isEmpty()) {
            SelectItemGroup patientGroup = new SelectItemGroup("👤 Hastalarım");
            SelectItem[] items = patients.stream()
                    .map(h -> new SelectItem(h.getId(), h.getUsername()))
                    .toArray(SelectItem[]::new);
            patientGroup.setSelectItems(items);
            list.add(patientGroup);
        }

        List<User> dietitians = userFacade.findByRoleEnum(RoleEnum.DIETITIAN);
        if (dietitians != null && !dietitians.isEmpty()) {
            SelectItemGroup dietitianGroup = new SelectItemGroup("🥗 Diyetisyenler");
            SelectItem[] items = dietitians.stream()
                    .map(d -> new SelectItem(d.getId(), d.getUsername()))
                    .toArray(SelectItem[]::new);
            dietitianGroup.setSelectItems(items);
            list.add(dietitianGroup);
        }
        return list;
    }

    public List<SelectItem> getDietitianRecipientList() {
        User k = getCurrentUser();
        List<SelectItem> list = new ArrayList<>();
        if (k == null) return list;

        List<User> patients = userFacade.getDoctorPatients(k.getId());
        if (patients != null && !patients.isEmpty()) {
            SelectItemGroup patientGroup = new SelectItemGroup("👤 Hastalarım");
            SelectItem[] items = patients.stream()
                    .map(h -> new SelectItem(h.getId(), h.getUsername()))
                    .toArray(SelectItem[]::new);
            patientGroup.setSelectItems(items);
            list.add(patientGroup);
        }

        List<User> doctors = userFacade.findByRoleEnum(RoleEnum.DOCTOR);
        if (doctors != null && !doctors.isEmpty()) {
            SelectItemGroup doctorGroup = new SelectItemGroup("👨‍⚕️ Doktorlar");
            SelectItem[] items = doctors.stream()
                    .map(d -> new SelectItem(d.getId(), d.getUsername()))
                    .toArray(SelectItem[]::new);
            doctorGroup.setSelectItems(items);
            list.add(doctorGroup);
        }
        return list;
    }

    public Long getRecipientId() { return recipientId; }
    public void setRecipientId(Long recipientId) { this.recipientId = recipientId; }
    public String getMessageContent() { return messageContent; }
    public void setMessageContent(String messageContent) { this.messageContent = messageContent; }
    public User getSelectedRecipient() { return selectedRecipient; }
    public void setSelectedRecipient(User selectedRecipient) { this.selectedRecipient = selectedRecipient; }
}


