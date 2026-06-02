package com.offerpilot.statussignal;

import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.search.FlagTerm;
import java.util.Properties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ImapSignalPoller {

    private final InboxConfigService configService;
    private final StatusSignalService signalService;

    public ImapSignalPoller(InboxConfigService configService, StatusSignalService signalService) {
        this.configService = configService;
        this.signalService = signalService;
    }

    @Scheduled(fixedDelayString = "${offerpilot.inbox.imap.fixed-delay-ms:60000}")
    public void poll() throws Exception {
        InboxConfigService.ResolvedInboxConfig imap = configService.activeConfig(1L).orElse(null);
        if (imap == null) {
            return;
        }

        Properties props = configService.mailProperties(imap);
        Session session = Session.getInstance(props);

        try (Store store = session.getStore("imap")) {
            store.connect(imap.host(), imap.username(), imap.appPassword());
            configService.identifyClient(store);
            Folder inbox = store.getFolder("INBOX");
            try {
                inbox.open(Folder.READ_WRITE);
                Message[] unread = inbox.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));
                int start = Math.max(0, unread.length - 20);
                for (int index = start; index < unread.length; index++) {
                    Message message = unread[index];
                    signalService.ingest(new StatusSignalService.IngestSignalRequest(
                            SignalSourceType.EMAIL,
                            null,
                            message.getFrom() == null ? "" : String.valueOf(message.getFrom()[0]),
                            message.getSubject(),
                            extractText(message),
                            message.getReceivedDate() == null ? null : message.getReceivedDate().toInstant()
                    ));
                    message.setFlag(Flags.Flag.SEEN, true);
                }
            } finally {
                if (inbox.isOpen()) {
                    inbox.close(false);
                }
            }
        }
    }

    private String extractText(Part part) throws Exception {
        if (part.isMimeType("text/plain")) {
            return String.valueOf(part.getContent());
        }
        if (part.isMimeType("text/html")) {
            String html = String.valueOf(part.getContent());
            return stripHtml(html);
        }
        if (part.getContent() instanceof Multipart multipart) {
            StringBuilder builder = new StringBuilder();
            for (int index = 0; index < multipart.getCount(); index++) {
                builder.append(extractText(multipart.getBodyPart(index))).append('\n');
            }
            return builder.toString();
        }
        return "";
    }

    private String stripHtml(String html) {
        return html
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)<p[^>]*>", "\n")
                .replaceAll("(?i)</p>", "\n")
                .replaceAll("(?i)<div[^>]*>", "\n")
                .replaceAll("(?i)</div>", "\n")
                .replaceAll("(?i)<tr[^>]*>", "\n")
                .replaceAll("(?i)</tr>", "\n")
                .replaceAll("(?i)<td[^>]*>", " ")
                .replaceAll("(?i)<li[^>]*>", "\n- ")
                .replaceAll("<[^>]+>", " ")
                .replaceAll("&nbsp;", " ")
                .replaceAll("&amp;", "&")
                .replaceAll("&lt;", "<")
                .replaceAll("&gt;", ">")
                .replaceAll("&quot;", "\"")
                .replaceAll("\\n{3,}", "\n\n")
                .replaceAll(" {2,}", " ")
                .trim();
    }
}
