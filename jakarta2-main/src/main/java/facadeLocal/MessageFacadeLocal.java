package facadeLocal;

import entity.Message;
import jakarta.ejb.Local;
import java.util.List;

@Local
public interface MessageFacadeLocal {
    void create(Message message);
    void edit(Message message);
    void remove(Message message);
    Message find(Object id);
    List<Message> findAll();
    List<Message> findByRecipient(Long recipientId);
}


