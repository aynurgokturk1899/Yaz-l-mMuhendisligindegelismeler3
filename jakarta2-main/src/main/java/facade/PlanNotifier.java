package facade;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;

@ApplicationScoped
public class PlanNotifier {
    public void committed(@Observes(during = TransactionPhase.AFTER_SUCCESS) PlanChanged change) {
        PlanSocket.publish(change);
    }
}
