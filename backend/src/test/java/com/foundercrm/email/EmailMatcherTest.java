package com.foundercrm.email;

import com.foundercrm.prospect.ProspectEntity;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmailMatcherTest {

    @Test
    void matchesSenderOrRecipientAndSkipsArchivedContacts() {
        ProspectEntity archived = person("old@northstarlabs.example", true);
        ProspectEntity live = person("olivia@northstarlabs.example", false);
        assertEquals(live, EmailMatcher.match(List.of(archived, live), "Olivia@northstarlabs.example", "alex@lumenpath.dev"));
        assertEquals(live, EmailMatcher.match(List.of(live), "alex@lumenpath.dev", "team@x.test, olivia@northstarlabs.example"));
        assertNull(EmailMatcher.match(List.of(archived), "old@northstarlabs.example", null));
        assertNull(EmailMatcher.match(List.of(live), "stranger@example.com", "other@example.com"));
    }

    private static ProspectEntity person(String email, boolean archived) {
        ProspectEntity prospect = new ProspectEntity();
        prospect.setEmail(email);
        prospect.setArchived(archived);
        return prospect;
    }
}
