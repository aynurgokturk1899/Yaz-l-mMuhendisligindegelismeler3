package bean;

import com.fasterxml.jackson.databind.ObjectMapper;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class ChatArchive {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Path root;

    ChatArchive(Path root) { this.root = root; }

    public static class Entry {
        public String mode;
        public long updated;
        public List<String[]> messages = new ArrayList<>();
    }

    public static final class Summary implements Serializable {
        private final String id, title, date, label;
        private final long updated;
        Summary(String id, Entry entry) {
            this.id = id;
            updated = entry.updated;
            title = entry.messages.get(0)[0].replaceAll("\\s+", " ");
            date = Instant.ofEpochMilli(entry.updated).atZone(ZoneId.of("Europe/Istanbul"))
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
            label = "general".equals(entry.mode) ? "Gemini" : "local".equals(entry.mode) ? "Yerel" : "Rehber";
        }
        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getDate() { return date; }
        public String getLabel() { return label; }
    }

    private Path directory(long user) {
        if (user <= 0) throw new IllegalArgumentException();
        return root.resolve(Long.toString(user));
    }

    private Path file(long user, String id) {
        return directory(user).resolve(UUID.fromString(id) + ".chat");
    }

    private Cipher cipher(int mode, long user, String id, byte[] nonce) throws IOException {
        Path key = root.resolve("archive.key");
        if (mode == Cipher.ENCRYPT_MODE && Files.notExists(key)) {
            byte[] secret = new byte[32];
            RANDOM.nextBytes(secret);
            Files.write(key, secret, StandardOpenOption.CREATE_NEW);
        }
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(mode, new SecretKeySpec(Files.readAllBytes(key), "AES"), new GCMParameterSpec(128, nonce));
            c.updateAAD((user + "/" + id).getBytes(UTF_8));
            return c;
        } catch (GeneralSecurityException e) { throw new IOException(e); }
    }

    synchronized Entry read(long user, String id) throws IOException {
        byte[] data = Files.readAllBytes(file(user, id));
        if (data.length < 28) throw new IOException();
        try {
            Cipher c = cipher(Cipher.DECRYPT_MODE, user, id, Arrays.copyOf(data, 12));
            return JSON.readValue(c.doFinal(data, 12, data.length - 12), Entry.class);
        } catch (GeneralSecurityException e) { throw new IOException(e); }
    }

    synchronized String append(long user, String id, String mode, String question, String answer) throws IOException {
        Files.createDirectories(directory(user));
        Entry entry = id == null ? new Entry() : read(user, id);
        if (id == null) id = UUID.randomUUID().toString();
        else if (!mode.equals(entry.mode)) throw new IOException();
        entry.mode = mode;
        entry.updated = System.currentTimeMillis();
        entry.messages.add(new String[]{question, answer});
        byte[] nonce = new byte[12];
        RANDOM.nextBytes(nonce);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(nonce);
        try {
            bytes.write(cipher(Cipher.ENCRYPT_MODE, user, id, nonce).doFinal(JSON.writeValueAsBytes(entry)));
        } catch (GeneralSecurityException e) { throw new IOException(e); }
        Path temp = Files.createTempFile(directory(user), "save", ".tmp");
        try {
            Files.write(temp, bytes.toByteArray());
            Files.move(temp, file(user, id), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temp); }
        return id;
    }

    synchronized List<Summary> list(long user) throws IOException {
        List<Summary> items = new ArrayList<>();
        if (Files.notExists(directory(user))) return items;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory(user), "*.chat")) {
            for (Path path : files) {
                String id = path.getFileName().toString().replace(".chat", "");
                items.add(new Summary(id, read(user, id)));
            }
        }
        items.sort(Comparator.comparingLong((Summary s) -> s.updated).reversed());
        return items;
    }

    synchronized List<String> notes(long user) throws IOException {
        List<String> notes = new ArrayList<>();
        for (Summary item : list(user)) {
            if (!"Yerel".equals(item.getLabel())) continue;
            Entry entry = read(user, item.getId());
            for (int i = entry.messages.size() - 1; i >= 0; i--) {
                String text = entry.messages.get(i)[0].strip();
                if (!text.regionMatches(true, 0, "Hatırla:", 0, 8)) continue;
                String note = text.substring(8).strip();
                if (!note.isEmpty() && !notes.contains(note)) notes.add(note);
                if (notes.size() == 8) return notes;
            }
        }
        return notes;
    }

    synchronized void delete(long user, String id) throws IOException {
        Files.delete(file(user, id));
    }
}