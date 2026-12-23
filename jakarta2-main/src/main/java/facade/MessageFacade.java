package facade;

import entity.Message;
import facadeLocal.MessageFacadeLocal;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import java.util.List;

@Stateless
public class MessageFacade extends AbstractFacade<Message> implements MessageFacadeLocal {

    @Override
    protected EntityManager getEntityManager() {
        return super.getEntityManager();
    }

    public MessageFacade() {
        super(Message.class);
    }

    @Override
    public List<Message> findByRecipient(Long recipientId) {
        return getEntityManager().createQuery(
                        "SELECT m FROM Message m WHERE m.recipient.id = :recipientId ORDER BY m.sentAt DESC",
                        Message.class)
                .setParameter("recipientId", recipientId)
                .getResultList();
    }
}


