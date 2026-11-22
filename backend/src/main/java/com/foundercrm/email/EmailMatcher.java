package com.foundercrm.email;

import com.foundercrm.prospect.ProspectEntity;

import java.util.List;
import java.util.Locale;

public final class EmailMatcher {

    private EmailMatcher() {
    }

    public static ProspectEntity match(List<ProspectEntity> prospects, String fromEmail, String toEmails) {
        String from = fromEmail == null ? "" : fromEmail.toLowerCase(Locale.ROOT);
        String to = toEmails == null ? "" : toEmails.toLowerCase(Locale.ROOT);
        for (ProspectEntity prospect : prospects) {
            if (prospect.getEmail() == null || prospect.isArchived()) {
                continue;
            }
            String email = prospect.getEmail().toLowerCase(Locale.ROOT);
            if (email.equals(from) || to.contains(email)) {
                return prospect;
            }
        }
        return null;
    }
}
