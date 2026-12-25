package com.jobs.job.service.email;

import com.jobs.job.entity.EmailCheckpoint;
import com.jobs.job.repository.EmailCheckpointRepository;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailReaderService {

    private final EmailCheckpointRepository checkpointRepository;

    private static final String MAILBOX = "LINKEDIN";

    @Value("${imap.host}")
    private String host;

    @Value("${imap.username}")
    private String username;

    @Value("${imap.password}")
    private String password;

    @Value("${imap.sender:jobalerts-noreply@linkedin.com}")
    private String sender;

    @Value("${imap.subject-filter:LinkedIn Job Alert}")
    private String subjectFilter;

    public List<String> readLinkedInJobEmails() {

        log.info("Polling inbox for LinkedIn emails");

        List<String> emailBodies = new ArrayList<>();
        Properties properties = buildProperties();
        Session session = Session.getInstance(properties);

        try (Store store = session.getStore("imaps")) {

            log.debug("Connecting to IMAP server");

            store.connect(host, username, password);

            log.info("IMAP connection successful");

            try (Folder inbox = store.getFolder("INBOX")) {

                inbox.open(Folder.READ_ONLY);
                UIDFolder uidFolder = (UIDFolder) inbox;

                log.info("Inbox opened successfully");
                int totalMessages = inbox.getMessageCount();

                log.info("Total inbox messages: {}", totalMessages);
                var optionalCheckpoint =
                        checkpointRepository.findById(MAILBOX);

                // First application run
                if (optionalCheckpoint.isEmpty()) {
                    long nextUid = uidFolder.getUIDNext();
                    if (nextUid < 1) {
                        throw new MessagingException(
                                "Unable to determine UIDNEXT"
                        );
                    }
                    long baselineUid = nextUid - 1;
                    EmailCheckpoint checkpoint =
                            new EmailCheckpoint();

                    checkpoint.setMailbox(MAILBOX);
                    checkpoint.setLastProcessedUid(baselineUid);

                    checkpointRepository.save(checkpoint);

                    log.info(
                            "Baseline UID initialized: {}",
                            baselineUid
                    );

                    log.info("Waiting for new job alert emails");
                    return List.of();
                }
                EmailCheckpoint checkpoint =
                        optionalCheckpoint.get();
                long lastProcessedUid =
                        checkpoint.getLastProcessedUid();

                log.info(
                        "Last processed UID: {}",
                        lastProcessedUid
                );
                if (totalMessages == 0) {

                    log.info("Inbox is empty");
                    return List.of();
                }

                // Fetch emails after the previous checkpoint
                Message[] messages = uidFolder.getMessagesByUID(
                        lastProcessedUid + 1,
                        UIDFolder.LASTUID
                );
                long maxUidSeen = lastProcessedUid;

                for (Message message : messages) {
                    if (message == null || message.isExpunged()) {
                        continue;
                    }
                    long uid = uidFolder.getUID(message);
                    if (uid <= lastProcessedUid) {
                        continue;
                    }

                    maxUidSeen = Math.max(maxUidSeen, uid);

                    // Validate sender
                    if (!isValidSender(message)) {

                        log.debug(
                                "Skipping unmatched sender UID={}",
                                uid
                        );
                        continue;
                    }

                    // Validate subject to prevent email loops
                    if (!isValidSubject(message)) {

                        log.debug(
                                "Skipping unmatched subject UID={}",
                                uid
                        );
                        continue;
                    }

                    log.info("New job alert found UID={}", uid);

                    log.debug(
                            "Email subject: {}",
                            message.getSubject()
                    );

                    // Extract email content
                    String body;
                    try {
                        body = extractText(message);
                    } catch (IOException e) {
                        throw new IOException("Cannot read email UID=" + uid
                                + ". Checkpoint unchanged for retry.", e);
                    }
                    if (body == null || body.isBlank()) {

                        log.warn(
                                "Empty email body UID={}",
                                uid
                        );
                        continue;
                    }

                    log.info(
                            "Extracted email content length: {}",
                            body.length()
                    );

                    emailBodies.add(body);
                }

                // Update checkpoint
                if (maxUidSeen > lastProcessedUid) {

                    checkpoint.setLastProcessedUid(maxUidSeen);

                    checkpointRepository.save(checkpoint);

                    log.info(
                            "Checkpoint updated to UID={}",
                            maxUidSeen
                    );
                }
                if (emailBodies.isEmpty()) {

                    log.info("No new job alert emails found");

                } else {

                    log.info(
                            "Total job alert emails extracted: {}",
                            emailBodies.size()
                    );
                }
            }

        } catch (AuthenticationFailedException e) {

            log.error(
                    "IMAP authentication failed. Check Gmail credentials.",
                    e
            );
            throw new IllegalStateException(
                    "IMAP authentication failed", e
            );

        } catch (MessagingException e) {

            log.error("IMAP connection or inbox error", e);
            throw new IllegalStateException(
                    "Unable to read inbox", e
            );

        } catch (Exception e) {

            log.error("Unexpected email processing error", e);
            throw new IllegalStateException(
                    "Email processing failed", e
            );

        } finally {

            log.info("Finished polling inbox");
        }
        return emailBodies;
    }

    // IMAP configuration
    private Properties buildProperties() {
        Properties props = new Properties();

        props.put("mail.store.protocol", "imaps");

        props.put("mail.imaps.port", "993");
        // Request complete MIME parts to avoid partial-fetch truncation.
        props.put("mail.imaps.partialfetch", "false");

        props.put("mail.imaps.ssl.enable", "true");

        props.put(
                "mail.imaps.ssl.checkserveridentity",
                "true"
        );

        // Connection timeout - 15 seconds
        props.put(
                "mail.imaps.connectiontimeout",
                "15000"
        );

        // Read timeout - 30 seconds
        props.put(
                "mail.imaps.timeout",
                "30000"
        );

        // Write timeout - 15 seconds
        props.put(
                "mail.imaps.writetimeout",
                "15000"
        );
        return props;
    }

    // Validate email sender
    private boolean isValidSender(Message message)
            throws MessagingException {

        Address[] addresses = message.getFrom();
        if (addresses == null || addresses.length == 0) {
            return false;
        }

        for (Address address : addresses) {
            if (address instanceof InternetAddress internetAddress) {
                if (sender.equalsIgnoreCase(
                        internetAddress.getAddress())) {
                    return true;
                }
            }
        }
        return false;
    }

    // Validate email subject
    private boolean isValidSubject(Message message)
            throws MessagingException {
        String subject = message.getSubject();
        if (subject == null || subject.isBlank()) {
            return false;
        }
        return subject.toLowerCase(Locale.ROOT)
                .startsWith(subjectFilter.toLowerCase(Locale.ROOT));
    }

    // Extract email content
    private String extractText(Part part) throws MessagingException, IOException {

        // Ignore attachments
        if (Part.ATTACHMENT.equalsIgnoreCase(
                part.getDisposition())) {
            return "";
        }

        // Plain text email
        if (part.isMimeType("text/plain")) {
            Object content = part.getContent();
            return content == null
                    ? ""
                    : content.toString().trim();
        }

        // HTML email
        if (part.isMimeType("text/html")) {
            Object content = part.getContent();
            if (content == null) {
                return "";
            }
            return Jsoup.parse(content.toString())
                    .wholeText()
                    .trim();
        }

        // Multipart alternative email
        if (part.isMimeType("multipart/alternative")) {
            Multipart multipart =
                    (Multipart) part.getContent();
            String fallback = "";
            IOException failure = null;

            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart candidate = multipart.getBodyPart(i);
                try {
                    String text = extractText(candidate);
                    if (text.isBlank()) {
                        continue;
                    }
                    if (candidate.isMimeType("text/plain")) {
                        return text;
                    }
                    fallback = text;
                } catch (IOException e) {
                    log.warn("Cannot read MIME alternative {} ({}). Checking other versions.",
                            i + 1, e.getClass().getSimpleName());
                    if (failure == null) {
                        failure = e;
                    } else if (failure != e) {
                        failure.addSuppressed(e);
                    }
                }
            }

            // Never acknowledge a failed decode as an empty message.
            if (fallback.isBlank() && failure != null) {
                throw failure;
            }
            return fallback;
        }

        // Other multipart emails
        if (part.isMimeType("multipart/*")) {
            Multipart multipart =
                    (Multipart) part.getContent();
            StringBuilder result = new StringBuilder();

            for (int i = 0; i < multipart.getCount(); i++) {
                String text = extractText(
                        multipart.getBodyPart(i)
                );
                if (text != null && !text.isBlank()) {

                    result.append(text).append("\n");
                }
            }
            return result.toString().trim();
        }

        // Forwarded email
        if (part.isMimeType("message/rfc822")) {
            return extractText((Part) part.getContent());
        }
        return "";
    }
}
