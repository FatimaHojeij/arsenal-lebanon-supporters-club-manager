package com.arsenal.lebanon.manager.service;

import com.arsenal.lebanon.manager.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${club.treasurer.whish.phone}")
    private String treasurerWhishPhone;

    public void sendApprovalEmail(Member member) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("the.arsenal.lebanon@gmail.com");
        message.setTo(member.getEmail());
        message.setSubject("Welcome to Arsenal Lebanon Supporters Club 🔴");
        message.setText(
                "Dear " + member.getTitle() + " " + member.getFirstName() + " " + member.getLastName() + ",\n\n" +
                        "We're delighted to inform you that your membership application has been approved!\n\n" +
                        "Your membership details:\n" +
                        "  ALSC Membership Number: " + member.getALSCMembershipNumber() + "\n" +
                        "  Membership valid until: " + member.getExpiryDate() + "\n\n" +
                        "You can now log in to the member portal to apply for match tickets.\n\n" +
                        "Up the Arsenal! 🔴\n" +
                        "Arsenal Lebanon Supporters Club"
        );
        mailSender.send(message);
    }

    public void sendTicketAllocationEmail(Member member, String opponent, int ticketsGranted,
                                          LocalDate matchDate, GameCategory category,
                                          ApplicationStatus previousStatus, Integer previousTicketsGranted) {
        int pricePerTicket = category.getTicketPrice();
        int totalPrice = pricePerTicket * ticketsGranted;

        String changeNotice = buildChangeNotice(previousStatus, previousTicketsGranted);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("the.arsenal.lebanon@gmail.com");
        message.setTo(member.getEmail());
        message.setSubject((changeNotice.isEmpty() ? "" : "[Updated] ") +
                "Your tickets for Arsenal vs " + opponent + " 🎟️");
        message.setText(
                "Dear " + member.getTitle() + " " + member.getFirstName() + " " + member.getLastName() + ",\n\n" +
                        changeNotice +
                        "Great news! Your ticket application has been approved.\n\n" +
                        "Match details:\n" +
                        "  Fixture:   Arsenal vs " + opponent + "\n" +
                        "  Date:      " + matchDate + "\n" +
                        "  Category:  " + category + "\n" +
                        "  Tickets:   " + ticketsGranted + "\n\n" +
                        "Amount due: $" + totalPrice + " (" + ticketsGranted + " x $" + pricePerTicket + " per ticket)\n\n" +
                        "Send the payment via Whish to: " + treasurerWhishPhone + "\n" +
                        "Please make the required payment within a week of receiving this message.\n\n" +
                        "Please note: Arsenal sends match tickets during the week of the match, not on the day of payment.\n\n" +

                        "For any questions or concerns please reply to this email.\n\n" +
                        "Up the Arsenal! 🔴\n" +
                        "Arsenal Lebanon Supporters Club"
        );
        mailSender.send(message);
    }

    public void sendRejectionEmail(Member member, String opponent, LocalDate matchDate,
                                   ApplicationStatus previousStatus, Integer previousTicketsGranted) {
        String changeNotice = buildChangeNotice(previousStatus, previousTicketsGranted);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("the.arsenal.lebanon@gmail.com");
        message.setTo(member.getEmail());
        message.setSubject((changeNotice.isEmpty() ? "" : "[Updated] ") +
                "Update on your application for Arsenal vs " + opponent);
        message.setText(
                "Dear " + member.getTitle() + " " + member.getFirstName() + " " + member.getLastName() + ",\n\n" +
                        changeNotice +
                        "Thank you for applying for tickets to the following match:\n\n" +
                        "  Fixture: Arsenal vs " + opponent + "\n" +
                        "  Date:    " + matchDate + "\n\n" +
                        "Unfortunately, we were unable to allocate you tickets for this match. " +
                        "Ticket demand is often higher than the tickets we're allocated, and priority " +
                        "is given based on attendance history and membership standing.\n\n" +
                        "We hope to see your application succeed for a future fixture.\n\n" +
                        "Up the Arsenal! 🔴\n" +
                        "Arsenal Lebanon Supporters Club"
        );
        mailSender.send(message);
    }

    public void sendPasswordResetEmail(Member member, String temporaryPassword) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("the.arsenal.lebanon@gmail.com");
        message.setTo(member.getEmail());
        message.setSubject("Your temporary password for ALSC 🔴");
        message.setText(
                "Dear " + member.getTitle() + " " + member.getFirstName() + " " + member.getLastName() + ",\n\n" +
                        "A temporary password has been generated for your account.\n\n" +
                        "Temporary password: " + temporaryPassword + "\n\n" +
                        "Please sign in immediately and change your password from your profile settings.\n\n" +
                        "Up the Arsenal! 🔴\n" +
                        "Arsenal Lebanon Supporters Club"
        );
        mailSender.send(message);
    }

    // Builds a short note describing the prior outcome so the member knows this
    // email supersedes an earlier one. Returns "" (no notice) for first-time emails.
    private String buildChangeNotice(ApplicationStatus previousStatus, Integer previousTicketsGranted) {
        if (previousStatus == null) {
            return "";
        }

        String previousDescription = switch (previousStatus) {
            case Accepted, Partially_Accepted ->
                    previousTicketsGranted + " ticket(s) allocated";
            case Rejected -> "your application had been rejected";
            default -> null;
        };

        if (previousDescription == null) {
            return "";
        }

        return "⚠️ UPDATE: This replaces our previous email about this match, where you were told: " +
                previousDescription + ". Please disregard that earlier email and go by this one instead.\n\n";
    }

    public void sendAdminSummaryEmail(List<Member> admins, String subject, String body) {
        if (admins.isEmpty()) return;

        String[] recipients = admins.stream().map(Member::getEmail).toArray(String[]::new);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("the.arsenal.lebanon@gmail.com");
        message.setTo("the.arsenal.lebanon@gmail.com"); // required by most SMTP servers alongside Bcc
        message.setBcc(recipients);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }

    public void sendBulkEmail(List<Member> recipientsList, String subject, String body) {
        if (recipientsList == null || recipientsList.isEmpty()) return;

        String[] recipients = recipientsList.stream()
                .map(Member::getEmail)
                .filter(e -> e != null && !e.isBlank())
                .toArray(String[]::new);

        if (recipients.length == 0) return;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("the.arsenal.lebanon@gmail.com");
        message.setTo("the.arsenal.lebanon@gmail.com");
        message.setBcc(recipients);
        message.setSubject(subject == null ? "" : subject);
        message.setText(body == null ? "" : body);
        mailSender.send(message);
    }

    public void sendDailyApplicationSummaryEmail(List<Member> treasurers,
                                                 List<Application> todaysApplications,
                                                 long totalOpenApplications,
                                                 Map<Game, Long> closeDeadlineCounts,
                                                 List<Game> recentlyClosedGames,
                                                 boolean isUrgent) {
        if (treasurers.isEmpty()) return;

        StringBuilder body = new StringBuilder();

        if (!recentlyClosedGames.isEmpty()) {
            body.append("Games Closed for Applications (auto-closed — deadline passed):\n");
            for (Game game : recentlyClosedGames) {
                body.append("  Arsenal vs ").append(game.getOpponent())
                        .append(" (").append(game.getMatchDate()).append(")")
                        .append(" — applications closed\n");
            }
            body.append("\n");
        }

        if (!closeDeadlineCounts.isEmpty()) {
            body.append("⚠️ Upcoming Deadlines — Action May Be Required:\n");
            for (var entry : closeDeadlineCounts.entrySet()) {
                var game = entry.getKey();
                long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), game.getDeadline());
                body.append("  ").append(entry.getValue()).append(" pending application(s) for Arsenal vs ")
                        .append(game.getOpponent())
                        .append(" — deadline in ").append(daysLeft).append(" day(s)\n");
            }
            body.append("\n");
        }

        body.append("New Applications Today:\n");
        if (todaysApplications.isEmpty()) {
            body.append("  No new applications today.\n");
        } else {
            for (var app : todaysApplications) {
                body.append("  ")
                        .append(app.getMember().getFirstName()).append(" ").append(app.getMember().getLastName())
                        .append(" x Arsenal vs ").append(app.getGame().getOpponent())
                        .append(" — ").append(app.getTicketsRequested()).append(" ticket(s) requested\n");
            }
        }

        body.append("\nTotal Open Applications: ").append(totalOpenApplications).append(" applications\n");

        body.append("\nUp the Arsenal! 🔴");

        String subject = isUrgent
                ? "⚠️ Application Summary — Action Required — " + LocalDate.now()
                : "📋 Bi-Weekly Application Summary — " + LocalDate.now();

        String[] recipients = treasurers.stream().map(Member::getEmail).toArray(String[]::new);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("the.arsenal.lebanon@gmail.com");
        message.setTo("the.arsenal.lebanon@gmail.com");
        message.setBcc(recipients);
        message.setSubject(subject);
        message.setText(body.toString());
        mailSender.send(message);
    }
}