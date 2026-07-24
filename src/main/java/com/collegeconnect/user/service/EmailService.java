package com.collegeconnect.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("phaboali540@gmail.com")
    private String fromAddress;

    @Value("${app.base-url}")
    private String baseUrl;

    // ── Verification OTP ──────────────────────────────────────────────────────

    @Async
    public void sendVerificationEmail(String to, String name, String otp) {
        String subject = "CollegeConnect — Verify Your Email";
        String body = """
            <div style="font-family:Arial,sans-serif;max-width:600px;margin:0 auto">
              <div style="background:#1A3C5E;padding:24px;text-align:center">
                <h1 style="color:#ffffff;margin:0">CollegeConnect</h1>
              </div>
              <div style="padding:32px;background:#f9f9f9">
                <h2 style="color:#1A3C5E">Hello, %s!</h2>
                <p>Your email verification code is:</p>
                <div style="font-size:36px;font-weight:bold;letter-spacing:8px;
                            background:#fff;padding:20px;text-align:center;
                            border:2px solid #2E75B6;border-radius:8px;color:#1A3C5E">
                  %s
                </div>
                <p style="color:#666;margin-top:20px">
                  This code expires in <strong>10 minutes</strong>.
                  If you did not create an account, please ignore this email.
                </p>
              </div>
            </div>
            """.formatted(name, otp);

        sendHtmlEmail(to, subject, body);
    }

    // ── Password Reset ────────────────────────────────────────────────────────

    @Async
    public void sendPasswordResetEmail(String to, String name, String resetToken) {
        String resetUrl = baseUrl + "/auth/reset-password?token=" + resetToken;
        String subject = "CollegeConnect — Reset Your Password";
        String body = """
            <div style="font-family:Arial,sans-serif;max-width:600px;margin:0 auto">
              <div style="background:#1A3C5E;padding:24px;text-align:center">
                <h1 style="color:#ffffff;margin:0">CollegeConnect</h1>
              </div>
              <div style="padding:32px;background:#f9f9f9">
                <h2 style="color:#1A3C5E">Hello, %s!</h2>
                <p>We received a request to reset your password. Click the button below:</p>
                <div style="text-align:center;margin:24px 0">
                  <a href="%s" style="background:#2E75B6;color:#fff;padding:14px 28px;
                     border-radius:6px;text-decoration:none;font-weight:bold">
                     Reset Password
                  </a>
                </div>
                <p style="color:#666">
                  This link expires in <strong>30 minutes</strong>.
                  If you did not request a password reset, please ignore this email.
                </p>
                <p style="color:#999;font-size:12px">%s</p>
              </div>
            </div>
            """.formatted(name, resetUrl, resetUrl);

        sendHtmlEmail(to, subject, body);
    }

    // ── Verification Result Notification ─────────────────────────────────────

    @Async
    public void sendVerificationApprovedEmail(String to, String name, String level) {
        String subject = "CollegeConnect — Verification Approved 🎉";
        String body = """
            <div style="font-family:Arial,sans-serif;max-width:600px;margin:0 auto">
              <div style="padding:32px;background:#f9f9f9">
                <h2 style="color:#1A3C5E">Congratulations, %s!</h2>
                <p>Your <strong>%s</strong> verification has been approved.</p>
                <p>Your profile now shows your verified academic status. 
                   This helps the community trust your expertise.</p>
              </div>
            </div>
            """.formatted(name, level);

        sendHtmlEmail(to, subject, body);
    }

    // ── Private Helper ────────────────────────────────────────────────────────

    private void sendHtmlEmail(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Email sent to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }
}
