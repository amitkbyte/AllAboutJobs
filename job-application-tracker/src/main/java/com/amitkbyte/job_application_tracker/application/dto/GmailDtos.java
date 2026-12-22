package com.amitkbyte.job_application_tracker.application.dto;

import com.amitkbyte.job_application_tracker.application.entity.GmailJobLead;
import java.time.Instant;

public final class GmailDtos {
    private GmailDtos() {}
    public record JobLeadResponse(Long id, String company, String role, String senderName,
                                  String subject, Instant receivedAt, String source, String sourceUrl) {
        public static JobLeadResponse from(GmailJobLead lead) {
            return new JobLeadResponse(lead.getId(), lead.getCompany(), lead.getRole(), lead.getSenderName(),
                lead.getSubject(), lead.getReceivedAt(), "Email",
                "https://mail.google.com/mail/u/0/#all/" + lead.getGmailMessageId());
        }
    }
    public record SyncResponse(int updatedApplications, int discoveredLeads) {}
}
