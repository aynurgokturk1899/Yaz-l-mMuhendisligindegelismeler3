package chat;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConversationTest {
    @Test void historyIsBoundedAndIsolated() throws Exception {
        Conversation c = new Conversation();
        String json = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Merhaba\"}]}}]}";
        for (int i=0; i<6; i++) assertEquals("Merhaba", c.accept("soru"+i, json));
        String payload = c.payload("devam");
        assertFalse(payload.contains("soru0"));
        assertTrue(payload.contains("soru5"));
        assertTrue(payload.contains("Merhaba"));
        assertFalse(new Conversation().payload("devam").contains("soru5"));
    }

    @Test void guideAndValidationStayLocal() {
        assertTrue(Conversation.guide("İlaçlarım nerede?").contains("İlaçlarım"));
        assertTrue(Conversation.guide("Doktoruma nasıl yazarım?").contains("Mesajlarım"));
        assertTrue(new Conversation().ask(" ").contains("1500"));
    }
}
