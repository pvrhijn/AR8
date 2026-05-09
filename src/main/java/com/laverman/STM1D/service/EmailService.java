package com.laverman.STM1D.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendContactEmail(String senderName, String senderEmail,
                                 String subject, String message) {
        try {
            MimeMessage mail = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mail, false, "UTF-8");

            helper.setFrom("fabianlaverman1@gmail.com");
            helper.setTo("Fabianlaverman1992@live.nl");
            helper.setReplyTo(senderEmail);
            helper.setSubject("AR-8 Contact: " + subject);
            helper.setText(
                    "Bericht van: " + senderName + "\n" +
                            "Email: " + senderEmail + "\n\n" +
                            message
            );

            mailSender.send(mail);
        } catch (Exception e) {
            throw new RuntimeException("Email verzenden mislukt: " + e.getMessage());
        }
    }

    public void sendWelcomeEmail(String toEmail, String name) {
        try {
            MimeMessage mail = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mail, true, "UTF-8");

            helper.setFrom("fabianlaverman1@gmail.com");
            helper.setTo(toEmail);
            helper.setSubject("Welkom bij AR-8 — Always Ready! 💪");

            String html = """
                <!DOCTYPE html>
                <html lang="nl">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                </head>
                <body style="margin:0;padding:0;background-color:#0f172a;font-family:Arial,sans-serif;">

                    <div style="max-width:560px;margin:0 auto;padding:40px 20px;">

                        <!-- Logo tekst -->
                        <div style="text-align:center;margin-bottom:32px;">
                            <h1 style="color:#ffffff;font-size:36px;font-weight:900;
                                       letter-spacing:4px;margin:0;">AR-8</h1>
                            <p style="color:#22c55e;font-size:13px;letter-spacing:3px;
                                      margin:4px 0 0 0;text-transform:uppercase;">
                                Always Ready
                            </p>
                        </div>

                        <!-- Welkomst kaart -->
                        <div style="background-color:#1e293b;border-radius:18px;
                                    padding:32px;margin-bottom:24px;
                                    border:1px solid #334155;">
                            <h2 style="color:#ffffff;font-size:22px;margin:0 0 12px 0;">
                                Welkom, NAAM_PLACEHOLDER 💪
                            </h2>
                            <p style="color:#cbd5e1;font-size:15px;line-height:1.7;margin:0;">
                                Je account is aangemaakt en je bent klaar om te beginnen.
                                De AR-8 app helpt jou je trainingen bij te houden,
                                personal records te bewaken en jezelf elke dag te overtreffen.
                            </p>
                        </div>

                        <!-- Stappenplan -->
                        <div style="background-color:#1e293b;border-radius:18px;
                                    padding:32px;margin-bottom:24px;
                                    border:1px solid #334155;">
                            <h3 style="color:#22c55e;font-size:16px;
                                       text-transform:uppercase;letter-spacing:1px;
                                       margin:0 0 20px 0;">
                                🚀 Zo ga je van start
                            </h3>

                            <!-- Stap 1 -->
                            <div style="display:flex;align-items:flex-start;margin-bottom:20px;">
                                <div style="background-color:#22c55e;color:#0f172a;
                                            font-weight:900;font-size:14px;
                                            width:28px;height:28px;border-radius:50%;
                                            text-align:center;line-height:28px;
                                            flex-shrink:0;margin-right:14px;margin-top:2px;">
                                    1
                                </div>
                                <div>
                                    <p style="color:#ffffff;font-weight:bold;
                                              font-size:15px;margin:0 0 4px 0;">
                                        Log in op de app
                                    </p>
                                    <p style="color:#94a3b8;font-size:14px;
                                              margin:0;line-height:1.5;">
                                        Ga naar
                                        <a href="https://ar-8.onrender.com"
                                           style="color:#22c55e;">
                                            ar-8.onrender.com
                                        </a>
                                        en log in met jouw gegevens.
                                    </p>
                                </div>
                            </div>

                            <!-- Stap 2 -->
                            <div style="display:flex;align-items:flex-start;margin-bottom:20px;">
                                <div style="background-color:#22c55e;color:#0f172a;
                                            font-weight:900;font-size:14px;
                                            width:28px;height:28px;border-radius:50%;
                                            text-align:center;line-height:28px;
                                            flex-shrink:0;margin-right:14px;margin-top:2px;">
                                    2
                                </div>
                                <div>
                                    <p style="color:#ffffff;font-weight:bold;
                                              font-size:15px;margin:0 0 4px 0;">
                                        Vul je profiel in
                                    </p>
                                    <p style="color:#94a3b8;font-size:14px;
                                              margin:0;line-height:1.5;">
                                        Ga naar <strong style="color:#cbd5e1;">Profiel</strong>
                                        en vul je naam en gegevens in zodat
                                        het systeem jou kent.
                                    </p>
                                </div>
                            </div>

                            <!-- Stap 3 -->
                            <div style="display:flex;align-items:flex-start;margin-bottom:20px;">
                                <div style="background-color:#22c55e;color:#0f172a;
                                            font-weight:900;font-size:14px;
                                            width:28px;height:28px;border-radius:50%;
                                            text-align:center;line-height:28px;
                                            flex-shrink:0;margin-right:14px;margin-top:2px;">
                                    3
                                </div>
                                <div>
                                    <p style="color:#ffffff;font-weight:bold;
                                              font-size:15px;margin:0 0 4px 0;">
                                        Vul je Personal Records in
                                    </p>
                                    <p style="color:#94a3b8;font-size:14px;
                                              margin:0;line-height:1.5;">
                                        Ga naar <strong style="color:#cbd5e1;">
                                        Personal Records</strong> en vul al je huidige
                                        maxima in. Het systeem gebruikt deze om
                                        automatisch je trainingsgewichten te berekenen.
                                    </p>
                                </div>
                            </div>

                            <!-- Stap 4 -->
                            <div style="display:flex;align-items:flex-start;">
                                <div style="background-color:#22c55e;color:#0f172a;
                                            font-weight:900;font-size:14px;
                                            width:28px;height:28px;border-radius:50%;
                                            text-align:center;line-height:28px;
                                            flex-shrink:0;margin-right:14px;margin-top:2px;">
                                    4
                                </div>
                                <div>
                                    <p style="color:#ffffff;font-weight:bold;
                                              font-size:15px;margin:0 0 4px 0;">
                                        Bekijk je eerste training
                                    </p>
                                    <p style="color:#94a3b8;font-size:14px;
                                              margin:0;line-height:1.5;">
                                        Ga naar <strong style="color:#cbd5e1;">
                                        Bekijk training</strong> en zie wat er
                                        vandaag op het programma staat.
                                        Log je score na de training — elke sessie telt!
                                    </p>
                                </div>
                            </div>
                        </div>

                        <!-- Motivatie -->
                        <div style="background:linear-gradient(135deg,#166534,#15803d);
                                    border-radius:18px;padding:28px 32px;
                                    margin-bottom:24px;text-align:center;">
                            <p style="color:#ffffff;font-size:18px;font-weight:bold;
                                      margin:0 0 8px 0;line-height:1.4;">
                                "De enige slechte training is de training die je niet hebt gedaan."
                            </p>
                            <p style="color:#86efac;font-size:13px;margin:0;">
                                Elke training brengt je dichter bij de volgende versie van jezelf.
                            </p>
                        </div>

                        <!-- CTA knop -->
                        <div style="text-align:center;margin-bottom:32px;">
                            <a href="https://ar-8.onrender.com"
                               style="display:inline-block;background-color:#22c55e;
                                      color:#0f172a;font-weight:900;font-size:16px;
                                      padding:16px 40px;border-radius:12px;
                                      text-decoration:none;letter-spacing:0.5px;">
                                Open AR-8 →
                            </a>
                        </div>

                        <!-- Footer -->
                        <div style="text-align:center;border-top:1px solid #334155;
                                    padding-top:24px;">
                            <p style="color:#475569;font-size:13px;margin:0;">
                                AR-8 — Always Ready Training App
                            </p>
                            <p style="color:#475569;font-size:12px;margin:8px 0 0 0;">
                                Vragen? Gebruik de contactpagina in de app.
                            </p>
                        </div>

                    </div>
                </body>
                </html>
                """.replace("NAAM_PLACEHOLDER", name);

            helper.setText(html, true);
            mailSender.send(mail);

        } catch (Exception e) {
            throw new RuntimeException("Welkomstmail verzenden mislukt: " + e.getMessage());
        }
    }

    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom("fabianlaverman1@gmail.com");
        mail.setTo(toEmail);
        mail.setSubject("AR-8 - Wachtwoord reset");
        mail.setText(
                "Hallo,\n\n" +
                        "Je hebt een wachtwoord reset aangevraagd voor je AR-8 account.\n\n" +
                        "Klik op de onderstaande link om je wachtwoord te wijzigen:\n" +
                        resetLink + "\n\n" +
                        "Deze link is 1 uur geldig.\n\n" +
                        "Als je dit niet hebt aangevraagd, kun je deze email negeren.\n\n" +
                        "Team AR-8"
        );
        mailSender.send(mail);
    }

    public void sendUitschrijfEmail(String naam, String email) {
        try {
            MimeMessage mail = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mail, false, "UTF-8");

            helper.setFrom("fabianlaverman1@gmail.com");
            helper.setTo("Fabianlaverman1992@live.nl");
            helper.setSubject("AR-8 — Atleet uitgeschreven ⚠️");
            helper.setText(
                    "Hallo Fabian,\n\n" +
                            "Een atleet heeft zich uitgeschreven als officieel AR-8 atleet.\n\n" +
                            "Naam:  " + naam + "\n" +
                            "Email: " + email + "\n\n" +
                            "De aanmelding staat nog in het archief in het admin paneel.\n\n" +
                            "Team AR-8"
            );

            mailSender.send(mail);
        } catch (Exception e) {
            throw new RuntimeException("Uitschrijf email mislukt: " + e.getMessage());
        }
    }
}