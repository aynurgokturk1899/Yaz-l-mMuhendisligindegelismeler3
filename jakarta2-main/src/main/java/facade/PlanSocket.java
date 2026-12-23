package facade;

import entity.User;
import enums.RoleEnum;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionBindingEvent;
import jakarta.servlet.http.HttpSessionBindingListener;
import jakarta.websocket.*;
import jakarta.websocket.server.*;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ServerEndpoint("/patient-plan")
public class PlanSocket {
    private static final Set<PlanSocket> clients = ConcurrentHashMap.newKeySet();
    private HttpSession session;
    private Session socket;
    private Long owner;

    // The key is created on the authenticated JSF page, never taken from a patient ID.
    private static final ConcurrentHashMap<String, HttpSession> sessions = new ConcurrentHashMap<>();

    private static final class Key implements HttpSessionBindingListener, java.io.Serializable {
        private final String value = UUID.randomUUID().toString();

        @Override
        public void valueUnbound(HttpSessionBindingEvent event) {
            sessions.remove(value);
        }
    }

    public static String token(HttpSession session) {
        synchronized (session) {
            Key key = (Key)session.getAttribute("patientPlanKey");
            if (key == null) {
                key = new Key();
                session.setAttribute("patientPlanKey", key);
            }
            sessions.put(key.value, session);
            return key.value;
        }
    }
    private Long currentPatient() {
        try {
            Object user = session == null ? null : session.getAttribute("user");
            if (user instanceof User && ((User)user).getRole() == RoleEnum.PATIENT)
                return ((User)user).getId();
        } catch (IllegalStateException expired) {
            // Session was invalidated on logout.
        }
        return null;
    }

    @OnOpen
    public void open(Session socket) {
        this.socket = socket;
        socket.setMaxIdleTimeout(15000);
    }

    @OnMessage
    public void subscribe(String key) throws IOException {
        if (session == null) {
            session = sessions.get(key);
            owner = currentPatient();
        }
        if (owner == null || session != sessions.get(key) || !owner.equals(currentPatient())) {
            socket.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Invalid session"));
            return;
        }
        socket.setMaxIdleTimeout(300000);
        clients.add(this);
        socket.getAsyncRemote().sendText("ready");
    }

    @OnClose
    public void close() { clients.remove(this); }

    static void publish(PlanChanged change) {
        for (PlanSocket client : clients) {
            if (!client.owner.equals(change.patientId)) continue;
            if (!client.owner.equals(client.currentPatient()) || !client.socket.isOpen()) {
                client.close();
                continue;
            }
            try {
                client.socket.getAsyncRemote().sendText(change.kind, result -> {
                    if (!result.isOK()) client.close();
                });
            } catch (IllegalStateException closed) {
                client.close();
            }
        }
    }
}
