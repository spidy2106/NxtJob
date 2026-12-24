package com.jobs.job.service.notification;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    public void sendJobAlert(
            String toEmail,
            String jobTitle,
            String company,
            int score,
            String source
    ) {

        try {

            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    StandardCharsets.UTF_8.name()
            );

            int matchScore = Math.max(0, Math.min(score, 100));

            helper.setTo(toEmail);

            helper.setSubject(
                    "🔥 " + matchScore + "% Match | "
                            + jobTitle + " at " + company
            );

            String htmlContent = buildEmailTemplate(
                    jobTitle,
                    company,
                    matchScore,
                    source
            );

            helper.setText(htmlContent, true);

            mailSender.send(message);

            log.info(
                    "Job alert sent successfully: company={}, score={}",
                    company,
                    matchScore
            );

        } catch (MessagingException | MailException e) {

            log.error("Failed to send job alert", e);

            throw new IllegalStateException(
                    "Unable to send job alert email", e
            );
        }
    }

    private String buildEmailTemplate(
            String jobTitle,
            String company,
            int score,
            String source
    ) {

        String scoreColor = getScoreColor(score);
        String matchLevel = getMatchLevel(score);

        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">
                </head>

                <body style="margin:0;
                             padding:20px;
                             background-color:#f1f5f9;
                             font-family:Arial,sans-serif;">

                    <div style="max-width:600px;
                                margin:0 auto;
                                background-color:#ffffff;
                                border-radius:16px;
                                overflow:hidden;
                                border:1px solid #e2e8f0;">

                        <!-- Header -->

                        <div style="background-color:#0f172a;
                                    padding:28px;
                                    text-align:center;">

                            <h1 style="color:#ffffff;
                                       margin:0;
                                       font-size:30px;">
                                NxtJob <span style="color:#38bdf8;">AI</span>
                            </h1>

                            <p style="color:#cbd5e1;
                                      font-size:14px;
                                      margin-bottom:0;">
                                Your Personal AI Job Assistant
                            </p>

                        </div>

                        <!-- Main Content -->

                        <div style="padding:30px;">

                            <h2 style="color:#0f172a;
                                       margin-top:0;">
                                🎯 New Job Match Found!
                            </h2>

                            <p style="color:#64748b;
                                      font-size:15px;
                                      line-height:1.6;">
                                We found a new opportunity matching
                                your career preferences.
                            </p>

                            <!-- Job Details -->

                            <div style="background-color:#f8fafc;
                                        border:1px solid #e2e8f0;
                                        border-radius:12px;
                                        padding:20px;
                                        margin-top:20px;">

                                <h2 style="color:#1e293b;
                                           margin:0 0 10px 0;
                                           font-size:21px;">
                                    %s
                                </h2>

                                <p style="color:#475569;
                                          font-size:16px;
                                          margin:8px 0;">
                                    🏢 %s
                                </p>

                                <p style="color:#64748b;
                                          font-size:14px;
                                          margin:8px 0;">
                                    📩 Source: %s
                                </p>

                            </div>

                            <!-- Match Score -->

                            <div style="text-align:center;
                                        padding:25px 0;">

                                <p style="font-size:14px;
                                          color:#64748b;
                                          font-weight:bold;
                                          letter-spacing:1px;">
                                    MATCH SCORE
                                </p>

                                <div style="font-size:52px;
                                            font-weight:bold;
                                            color:%s;">
                                    %d%%
                                </div>

                                <p style="font-size:18px;
                                          font-weight:bold;
                                          color:%s;
                                          margin:8px 0;">
                                    %s
                                </p>

                                <!-- Progress Bar -->

                                <div style="background-color:#e2e8f0;
                                            border-radius:20px;
                                            height:14px;
                                            margin-top:20px;
                                            overflow:hidden;">

                                    <div style="background-color:%s;
                                                width:%d%%;
                                                height:14px;
                                                border-radius:20px;">
                                    </div>

                                </div>

                            </div>

                            <!-- Information -->

                            <div style="background-color:#eff6ff;
                                        border-left:4px solid #3b82f6;
                                        padding:15px;
                                        border-radius:6px;">

                                <p style="color:#1e40af;
                                          font-size:14px;
                                          line-height:1.6;
                                          margin:0;">
                                    💡 This opportunity was selected
                                    based on your preferred roles,
                                    technical skills and location.
                                </p>

                            </div>

                            <p style="color:#475569;
                                      font-size:15px;
                                      text-align:center;
                                      margin-top:25px;">
                                Log in to your dashboard to view
                                complete job details.
                            </p>

                        </div>

                        <!-- Footer -->

                        <div style="background-color:#f8fafc;
                                    padding:20px;
                                    text-align:center;
                                    border-top:1px solid #e2e8f0;">

                            <p style="color:#64748b;
                                      font-size:13px;
                                      margin:0;">
                                Powered by NxtJob AI
                            </p>

                            <p style="color:#94a3b8;
                                      font-size:12px;
                                      margin-top:8px;">
                                Smarter job discovery for your next
                                career move.
                            </p>

                        </div>

                    </div>

                </body>
                </html>
                """.formatted(
                escape(jobTitle),
                escape(company),
                escape(source),
                scoreColor,
                score,
                scoreColor,
                matchLevel,
                scoreColor,
                score
        );
    }

    private String getScoreColor(int score) {

        if (score >= 90) return "#16a34a";
        if (score >= 80) return "#22c55e";
        if (score >= 70) return "#2563eb";
        if (score >= 60) return "#f59e0b";

        return "#ef4444";
    }

    private String getMatchLevel(int score) {

        if (score >= 90) return "Excellent Match";
        if (score >= 80) return "Strong Match";
        if (score >= 70) return "Good Match";
        if (score >= 60) return "Moderate Match";

        return "Low Match";
    }

    private String escape(String value) {

        return value == null
                ? "Unknown"
                : HtmlUtils.htmlEscape(value);
    }
}