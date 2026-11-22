package com.foundercrm.email;

import java.time.Instant;
import java.util.List;

public interface RemoteMailbox {

    List<RemoteMessage> listProspectMail(String accessToken, String query);

    void send(String accessToken, String rawRfc822);

    record RemoteMessage(
            String providerMessageId,
            String providerThreadId,
            String fromEmail,
            String fromName,
            String toEmails,
            String subject,
            String body,
            Instant sentAt
    ) {
    }
}
