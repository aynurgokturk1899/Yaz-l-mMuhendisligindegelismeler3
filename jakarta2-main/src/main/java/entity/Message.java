package entity;
import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Date;

@Entity
@Table(name = "messages")
public class Message implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "sender_id")
    private User sender;

    @ManyToOne
    @JoinColumn(name = "recipient_id")
    private User recipient;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "sent_at")
    private Date sentAt;

    public Message() {}

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }

    public User getSender() { return sender; }

    public void setSender(User sender) { this.sender = sender; }

    public User getRecipient() { return recipient; }

    public void setRecipient(User recipient) { this.recipient = recipient; }

    public String getContent() { return content; }

    public void setContent(String content) { this.content = content; }

    public Date getSentAt() { return sentAt; }

    public void setSentAt(Date sentAt) { this.sentAt = sentAt; }

}




