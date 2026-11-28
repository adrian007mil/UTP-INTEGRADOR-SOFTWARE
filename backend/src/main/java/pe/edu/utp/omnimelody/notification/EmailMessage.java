package pe.edu.utp.omnimelody.notification;

import java.util.List;

public record EmailMessage(String to, String subject, String html, List<Attachment> attachments) {

    public record Attachment(String fileName, String contentType, byte[] content) {
    }

    public static EmailMessage withoutAttachments(String to, String subject, String html) {
        return new EmailMessage(to, subject, html, List.of());
    }
}
