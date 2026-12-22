package com.scholarshipfinder.service;

import com.scholarshipfinder.entity.*;
import com.scholarshipfinder.repository.*;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/** Sends one reminder about 7 days before and one 1 day before each saved deadline. */
@Service
public class ReminderService {
    private final SavedScholarshipRepository saved;
    private final NotificationRepository notifications;
    private final ScholarshipRepository scholarships;
    private final MailService mail;
    private final Clock clock;

    public ReminderService(SavedScholarshipRepository saved, NotificationRepository notifications,
                           ScholarshipRepository scholarships, MailService mail, Clock clock) {
        this.saved = saved;
        this.notifications = notifications;
        this.scholarships = scholarships;
        this.mail = mail;
        this.clock = clock;
    }

    public record Summary(boolean emailConfigured, int sent, int failed) { }

    public record TestSummary(boolean emailConfigured, int eligible, int sent, int failed) { }

    public synchronized Summary sendDueReminders() {
        if (!mail.isConfigured()) return new Summary(false, 0, 0);
        LocalDate today = LocalDate.now(clock);
        int sent = 0;
        int failed = 0;
        for (SavedScholarship item : saved.findByScholarshipDeadlineBetween(today, today.plusDays(7))) {
            User user = item.getUser();
            Scholarship s = item.getScholarship();
            long daysLeft = ChronoUnit.DAYS.between(today, s.getDeadline());
            if (daysLeft <= 0) continue;
            int bucket = daysLeft == 1 ? 1 : 7;

            Notification n = notifications.findByUserIdAndScholarshipIdAndDeadlineAndDaysBefore(
                    user.getId(), s.getId(), s.getDeadline(), bucket).orElse(null);
            // Only new or previously failed reminders are sent. This prevents duplicates.
            if (n != null && !"FAILED".equals(n.getStatus())) continue;
            if (n == null) {
                n = new Notification();
                n.setUser(user);
                n.setScholarship(s);
                n.setDeadline(s.getDeadline());
                n.setDaysBefore(bucket);
            }
            n.setStatus("PENDING");
            try {
                n = notifications.saveAndFlush(n);
            } catch (DataIntegrityViolationException alreadyClaimed) {
                continue;
            }
            boolean ok = mail.send(user.getEmail(), "Deadline reminder: " + s.getName(),
                    "Hello " + user.getFullName() + ",\n\n\"" + s.getName() + "\" closes on " + s.getDeadline()
                            + " (" + daysLeft + " day(s) left).\nApply here: " + s.getApplicationUrl());
            n.setStatus(ok ? "SENT" : "FAILED");
            n.setSentAt(ok ? LocalDateTime.now(clock) : null);
            notifications.save(n);
            if (ok) sent++; else failed++;
        }
        return new Summary(true, sent, failed);
    }

    /** Sends a clearly labelled TEST/DEMO reminder to students who saved the given scholarship, without touching notifications. */
    public TestSummary sendTestReminder(Long scholarshipId) {
        Scholarship s = scholarships.findById(scholarshipId)
                .orElseThrow(() -> new com.scholarshipfinder.exception.ApiException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Scholarship not found"));
        if (!mail.isConfigured()) return new TestSummary(false, 0, 0, 0);
        var entries = saved.findByScholarshipId(scholarshipId);
        int sent = 0;
        int failed = 0;
        for (SavedScholarship item : entries) {
            User user = item.getUser();
            String deadlineText = s.getDeadline() == null ? "Unavailable" : s.getDeadline().toString();
            boolean ok = mail.send(user.getEmail(), "[TEST/DEMO REMINDER] Deadline reminder: " + s.getName(),
                    "TEST/DEMO REMINDER (not a scheduled reminder)\n\nHello " + user.getFullName()
                            + ",\n\n\"" + s.getName() + "\" has deadline: " + deadlineText
                            + ".\nApply here: " + s.getApplicationUrl());
            if (ok) sent++; else failed++;
        }
        return new TestSummary(true, entries.size(), sent, failed);
    }
}
