package com.scholarshipfinder.scheduler;

import com.scholarshipfinder.service.ReminderService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReminderScheduler {
    private final ReminderService reminders;

    public ReminderScheduler(ReminderService reminders) {
        this.reminders = reminders;
    }

    @Scheduled(cron = "${app.reminder.cron}", zone = "${app.time-zone}")
    public void run() {
        reminders.sendDueReminders();
    }
}
