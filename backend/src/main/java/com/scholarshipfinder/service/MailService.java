package com.scholarshipfinder.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private final JavaMailSender sender;
    private final String from;
    private final String password;

    public MailService(JavaMailSender sender, @Value("${spring.mail.username}") String from,
                       @Value("${spring.mail.password}") String password) {
        this.sender = sender;
        this.from = from;
        this.password = password;
    }

    public boolean isConfigured() {
        return !from.isBlank() && !password.isBlank();
    }

    /** Returns false (and never throws) when email is not set up or sending fails. */
    public boolean send(String to, String subject, String text) {
        if (!isConfigured()) return false;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        try {
            sender.send(message);
            return true;
        } catch (MailException e) {
            log.warn("Email could not be sent: {}", e.getMessage());
            return false;
        }
    }
}
