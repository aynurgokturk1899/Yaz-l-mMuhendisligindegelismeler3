package bean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import static org.junit.jupiter.api.Assertions.*;

class LocalChatTest {
    @Test void limitAndReset() {
        ChatBean bean = new ChatBean();
        assertEquals("local", bean.getMode());
        bean.setQuestion("a".repeat(301));
        bean.submit();
        assertTrue(bean.getTurns().get(0).getAnswer().contains("300"));
        bean.setMode("guide");
        assertTrue(bean.getTurns().isEmpty());
        for (String prompt : bean.getSuggestions()) {
            bean.setQuestion(prompt);
            bean.submit();
        }
        assertEquals(3, bean.getTurns().size());
        assertEquals(bean.getSuggestions().get(0), bean.getTurns().get(0).getQuestion());
        assertNull(bean.getQuestion());
        bean.reset();
        assertTrue(bean.getTurns().isEmpty());
    }

    @Test @EnabledIfSystemProperty(named="localChat", matches="true")
    void localContext() {
        ChatBean bean = new ChatBean();
        bean.setQuestion("Adım Deniz");
        bean.submit();
        bean.setQuestion("Adım neydi?");
        bean.submit();
        assertTrue(bean.getTurns().get(1).getAnswer().contains("Deniz"));
    }

    @Test @EnabledIfSystemProperty(named="localChat", matches="true")
    void realModel() {
        ChatBean bean = new ChatBean();
        bean.setQuestion("Doktoruma mesaj yazmak için ne yapayım?");
        bean.submit();
        assertTrue(bean.getTurns().get(0).getAnswer().contains("Mesajlarım"), bean.getTurns().get(0).getAnswer());
    }
}