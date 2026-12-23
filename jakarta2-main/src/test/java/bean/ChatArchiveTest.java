package bean;

import java.io.IOException;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ChatArchiveTest {
    @Test void explicitNotesArePrivate(@TempDir Path root) throws Exception {
        ChatArchive archive = new ChatArchive(root);
        String id = archive.append(1, null, "local", "Hatırla: Kedim Pamuk", "Peki");
        archive.append(1, null, "general", "Hatırla: başka", "Peki");
        assertEquals(java.util.List.of("Kedim Pamuk"), archive.notes(1));
        assertTrue(archive.notes(2).isEmpty());
        archive.delete(1, id);
        assertTrue(archive.notes(1).isEmpty());
    }

    @Test void persistenceAndOwnership(@TempDir Path root) throws Exception {
        ChatArchive a = new ChatArchive(root);
        String id = a.append(1, null, "local", "private question", "Türkçe yanıt");
        a.append(1, id, "local", "ikinci soru", "ikinci yanıt");
        ChatArchive reopened = new ChatArchive(root);
        assertEquals(1, reopened.list(1).size());
        assertEquals("Türkçe yanıt", reopened.read(1,id).messages.get(0)[1]);
        assertEquals(2, reopened.read(1,id).messages.size());
        assertTrue(reopened.list(2).isEmpty());
        assertThrows(IOException.class, () -> reopened.read(2,id));
        assertThrows(IOException.class, () -> reopened.delete(2,id));
        assertThrows(IOException.class, () -> reopened.append(1,id,"general","x","y"));
        Path data = root.resolve("1").resolve(id+".chat");
        assertFalse(new String(Files.readAllBytes(data)).contains("private question"));
        Files.createDirectory(root.resolve("2"));
        Files.copy(data,root.resolve("2").resolve(id+".chat"));
        assertThrows(IOException.class, () -> reopened.read(2,id));
        reopened.delete(1,id);
        assertTrue(reopened.list(1).isEmpty());
    }
}