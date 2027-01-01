package edu.university.scholarship.workflow;

import edu.university.scholarship.config.Db;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

// Observer implementation that sends award and check-collection emails using Jakarta Mail
// and records every send result in the email_logs table.
public final class EmailNotificationService implements SelectionObserver {
    private static final Logger LOGGER = Logger.getLogger(EmailNotificationService.class.getName());

    @Override
    public void onAwardsConfirmed(long runId) {
        String sql = "SELECT c.candidate_id, s.full_name, s.email, b.batch_name, r.period_code "
                + "FROM candidates c "
                + "JOIN selection_runs r ON r.run_id = c.run_id "
                + "JOIN students s ON s.student_id = c.student_id "
                + "JOIN batches b ON b.batch_id = c.batch_id "
                + "WHERE c.run_id = ? AND c.decision = 'SELECTED'";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, runId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    long candidateId = result.getLong("candidate_id");
                    String name = result.getString("full_name");
                    String email = result.getString("email");
                    String batch = result.getString("batch_name");
                    String period = result.getString("period_code");

                    String subject = "Scholarship Award Confirmation (" + period + ")";
                    String body = "Dear " + name + ",\n\n"
                            + "Congratulations! You have been selected for the university scholarship "
                            + "for batch " + batch + " (" + period + ").\n\n"
                            + "We will notify you again when your payment check is ready for collection.\n\n"
                            + "University Scholarship Office";

                    sendAndLog(connection, candidateId, "AWARD", email, subject, body);
                }
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "Could not load selected candidates for award emails.", ex);
        }
    }

    @Override
    public void onCheckPrepared(long candidateId) {
        String sql = "SELECT s.full_name, s.email, b.batch_name, r.period_code "
                + "FROM candidates c "
                + "JOIN selection_runs r ON r.run_id = c.run_id "
                + "JOIN students s ON s.student_id = c.student_id "
                + "JOIN batches b ON b.batch_id = c.batch_id "
                + "WHERE c.candidate_id = ?";

        try (Connection connection = Db.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, candidateId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    String name = result.getString("full_name");
                    String email = result.getString("email");
                    String batch = result.getString("batch_name");
                    String period = result.getString("period_code");

                    String subject = "Scholarship Payment Check Ready (" + period + ")";
                    String body = "Dear " + name + ",\n\n"
                            + "Your scholarship payment check for batch " + batch + " (" + period + ") "
                            + "is now prepared and ready for collection at the Scholarship Office.\n\n"
                            + "Please bring your university ID card.\n\n"
                            + "University Scholarship Office";

                    sendAndLog(connection, candidateId, "CHECK_COLLECTION", email, subject, body);
                }
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "Could not load candidate details for check-collection email.", ex);
        }
    }

    private void sendAndLog(Connection connection, long candidateId, String emailType,
            String recipient, String subject, String body) {
        String status = "SENT";
        String errorMessage = null;

        try {
            sendSmtpEmail(recipient, subject, body);
        } catch (Exception ex) {
            status = "FAILED";
            errorMessage = ex.getMessage();
            if (errorMessage != null && errorMessage.length() > 490) {
                errorMessage = errorMessage.substring(0, 490);
            }
        }

        String logSql = "INSERT INTO email_logs (candidate_id, email_type, recipient_email, status, error_message) "
                + "VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "recipient_email = VALUES(recipient_email), "
                + "status = VALUES(status), "
                + "error_message = VALUES(error_message), "
                + "sent_at = CURRENT_TIMESTAMP";
        try (PreparedStatement statement = connection.prepareStatement(logSql)) {
            statement.setLong(1, candidateId);
            statement.setString(2, emailType);
            statement.setString(3, recipient);
            statement.setString(4, status);
            statement.setString(5, errorMessage);
            statement.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "Could not write to email_logs.", ex);
        }
    }

    private void sendSmtpEmail(String recipient, String subject, String body) throws MessagingException {
        String host = System.getenv("SMTP_HOST");
        if (host == null || host.isBlank()) {
            throw new MessagingException("SMTP_HOST is not configured.");
        }

        String port = System.getenv("SMTP_PORT");
        if (port == null || port.isBlank()) {
            port = "587";
        }
        String user = System.getenv("SMTP_USER");
        String password = System.getenv("SMTP_PASSWORD");
        String from = System.getenv("SMTP_FROM");
        if (from == null || from.isBlank()) {
            from = (user != null && !user.isBlank()) ? user : "scholarship@university.edu";
        }

        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.starttls.enable", "true");
        // Give up after 10 seconds, so an unreachable mail server cannot block the email thread.
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        Session session;
        if (user != null && !user.isBlank() && password != null) {
            props.put("mail.smtp.auth", "true");
            session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(user, password);
                }
            });
        } else {
            session = Session.getInstance(props);
        }

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(from));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));
        message.setSubject(subject);
        message.setText(body);
        Transport.send(message);
    }
}
