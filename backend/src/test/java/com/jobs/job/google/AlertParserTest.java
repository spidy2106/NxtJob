package com.jobs.job.google;

import com.jobs.job.entity.UserPreference;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AlertParserTest {
    private byte[] mail(String from, String href) {
        return ("From: LinkedIn <"+from+">\r\nSubject: Test\r\nContent-Type: text/html; charset=UTF-8\r\n\r\n"
            +"<div><a href=\""+href+"\">Java Backend Developer</a>\nOrbit Test · Kolkata</div>")
            .getBytes(StandardCharsets.UTF_8);
    }

    @Test void extractsCanonicalListing() throws Exception {
        var list=AlertParser.parse(mail("jobalerts-noreply@linkedin.com",
            "https://www.linkedin.com/jobs/view/1234567/?tracking=sample"));
        assertEquals(1,list.size());
        var row=list.get(0);
        assertEquals("Orbit Test",row.company());
        assertEquals("Kolkata",row.location());
        assertEquals("https://www.linkedin.com/jobs/view/1234567/",row.description());
        var pref=UserPreference.builder().preferredRoles("Java Backend Developer")
            .preferredLocations("Kolkata").techStack("Java").build();
        assertEquals(100,AlertParser.score(row,pref));
        pref.setRemoteOnly(true);
        assertEquals(0,AlertParser.score(row,pref));
    }

    @Test void excludesUnrecognizedSendersAndHosts() throws Exception {
        assertTrue(AlertParser.parse(mail("someone@example.test",
            "https://www.linkedin.com/jobs/view/1234567/")).isEmpty());
        assertTrue(AlertParser.parse(mail("jobs-noreply@linkedin.com",
            "https://www.linkedin.com.example.test/jobs/view/1234567/")).isEmpty());
    }
}
