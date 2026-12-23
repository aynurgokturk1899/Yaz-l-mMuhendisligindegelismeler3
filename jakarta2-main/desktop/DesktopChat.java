import chat.Conversation;
import javax.swing.*;
import java.awt.*;

public class DesktopChat {
    private Conversation chat = new Conversation();

    private void open() {
        JFrame frame = new JFrame("Sohbet");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JTextArea log = new JTextArea(20, 50);
        log.setEditable(false);
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        JTextField input = new JTextField();
        JButton send = new JButton("Gönder");
        JButton clear = new JButton("Yeni sohbet");
        JPanel bar = new JPanel(new BorderLayout());
        bar.add(input);
        bar.add(send, BorderLayout.EAST);
        bar.add(clear, BorderLayout.WEST);
        clear.addActionListener(e -> {
            chat = new Conversation();
            log.setText("");
            input.setText("");
        });
        send.addActionListener(e -> {
            String q = input.getText().trim();
            if (q.isEmpty()) return;
            log.append("Siz · " + q + "\n");
            input.setText("");
            send.setEnabled(false);
            clear.setEnabled(false);
            send.setText("Bekleyin…");
            new SwingWorker<String,Void>() {
                protected String doInBackground() { return chat.ask(q); }
                protected void done() {
                    try { log.append("Asistan · " + get() + "\n\n"); }
                    catch (Exception ex) { log.append("Yanıt alınamadı.\n"); }
                    log.setCaretPosition(log.getDocument().getLength());
                    send.setEnabled(true);
                    clear.setEnabled(true);
                    send.setText("Gönder");
                    input.requestFocusInWindow();
                }
            }.execute();
        });
        frame.add(new JLabel("Google Gemini • Kişisel bilgi veya sağlık verisi paylaşmayın."), BorderLayout.NORTH);
        frame.add(new JScrollPane(log));
        frame.add(bar, BorderLayout.SOUTH);
        frame.getRootPane().setDefaultButton(send);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DesktopChat().open());
    }
}
