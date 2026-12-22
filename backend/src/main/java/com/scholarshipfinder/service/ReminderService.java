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
    private final MailService mail;
    private final Clock clock;

    public ReminderService(SavedScholarshipRepository saved, NotificationRepository notifications,
                           MailService mail, Clock clock) {
        this.saved = saved;
        this.notifications = notifications;
        this.mail = mail;
        this.clock = clock;
    }

    public record Summary(boolean emailConfigured, int sent, int failed) { }

    public synchronized Summary sendDueReminders() {
        if (!mail.isConfigured()) return new Summary(false, 0, 0);
        LocalDate today = LocalDate.now(clock);
        int sent = 0;
        int failed = 0;
        for (SavedScholarship item : saved.findByScholarshipDeadlineBetween(today, today.plusDays(7))) {
            User user = item.getUser();
            Scholarship s = item.getScholarship();
            long daysLeft = ChronoUnit.DAYS.between(today, s.getDeadline());
            int bucket = daysLeft <= 1 ? 1 : 7;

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
}
