package tr.edu.cinema.service;

import jakarta.activation.DataHandler;
import jakarta.mail.Authenticator;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import tr.edu.cinema.model.AppUser;
import tr.edu.cinema.model.Film;
import tr.edu.cinema.model.Screening;
import jakarta.mail.util.ByteArrayDataSource;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

public final class ReservationEmailService {
    private ReservationEmailService() { }

    public static String sendTicket(AppUser user, Screening screening,
                                    long reservationId, String seats,
                                    int ticketCount, Film film) {
        String sender = System.getenv("CINEMA_MAIL_USER");
        String appPassword = System.getenv("CINEMA_MAIL_APP_PASSWORD");
        boolean missingSender = sender == null || sender.isBlank();
        boolean missingPassword = appPassword == null || appPassword.isBlank();
        if (missingSender && missingPassword) {
            return "E-posta gönderilmedi: CINEMA_MAIL_USER ve "
                    + "CINEMA_MAIL_APP_PASSWORD uygulamaya ulaşmadı.";
        }
        if (missingSender) {
            return "E-posta gönderilmedi: CINEMA_MAIL_USER uygulamaya ulaşmadı.";
        }
        if (missingPassword) {
            return "E-posta gönderilmedi: CINEMA_MAIL_APP_PASSWORD uygulamaya ulaşmadı.";
        }

        try {
            boolean wednesday = TicketPricing.isWednesday(screening.startsAt());
            BigDecimal unitPrice = TicketPricing.discountedPrice(
                    screening.ticketPrice(), screening.startsAt());
            BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(ticketCount));
            String priceLine = wednesday
                    ? "Normal fiyat: " + screening.ticketPrice() + " TL\n"
                      + "Halk Günü indirimi: %20\n"
                      + "İndirimli fiyat: " + unitPrice + " TL / bilet\n"
                    : "Bilet fiyatı: " + unitPrice + " TL / bilet\n";

            Properties properties = new Properties();
            properties.put("mail.smtp.host", "smtp.gmail.com");
            properties.put("mail.smtp.port", "465");
            properties.put("mail.smtp.auth", "true");
            properties.put("mail.smtp.ssl.enable", "true");
            properties.put("mail.smtp.ssl.checkserveridentity", "true");
            properties.put("mail.smtp.connectiontimeout", "10000");
            properties.put("mail.smtp.timeout", "10000");
            properties.put("mail.smtp.writetimeout", "10000");
            Session session = Session.getInstance(properties, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(sender, appPassword);
                }
            });

            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(sender, "Cinema Bilet Sistemi", "UTF-8"));
            message.setRecipients(Message.RecipientType.TO,
                    InternetAddress.parse(user.email(), false));
            message.setSubject("Sinema biletiniz hazır - #" + reservationId, "UTF-8");
            String body = "Merhaba " + user.fullName() + ",\n\n"
                    + "Rezervasyonunuz tamamlandı.\n"
                    + "Rezervasyon no: #" + reservationId + "\n"
                    + "Film: " + screening.filmTitle() + "\n"
                    + "Sinema: " + screening.cinemaName() + "\n"
                    + "Salon: " + screening.auditoriumName() + "\n"
                    + "Tarih ve saat: " + screening.startsAt().format(
                            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")) + "\n"
                    + "Koltuklar: " + seats + "\n"
                    + priceLine
                    + "Toplam: " + total + " TL\n\n"
                    + "İyi seyirler!";

            byte[] posterBytes = readPoster(film);
            String posterType = posterMimeType(film);
            MimeBodyPart plainPart = new MimeBodyPart();
            plainPart.setText(body, "UTF-8");
            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(createHtml(user, screening, reservationId,
                    seats, ticketCount, unitPrice, total, wednesday,
                    posterBytes != null), "text/html; charset=UTF-8");
            Multipart alternative = new jakarta.mail.internet.MimeMultipart("alternative");
            alternative.addBodyPart(plainPart);
            alternative.addBodyPart(htmlPart);

            MimeBodyPart alternativePart = new MimeBodyPart();
            alternativePart.setContent(alternative);
            Multipart related = new jakarta.mail.internet.MimeMultipart("related");
            related.addBodyPart(alternativePart);
            if (posterBytes != null) {
                MimeBodyPart posterPart = new MimeBodyPart();
                posterPart.setDataHandler(new DataHandler(
                        new ByteArrayDataSource(posterBytes, posterType)));
                posterPart.setHeader("Content-ID", "<film-poster>");
                posterPart.setDisposition(MimeBodyPart.INLINE);
                posterPart.setFileName("film-afisi" + posterExtension(posterType));
                related.addBodyPart(posterPart);
            }
            message.setContent(related);
            Transport.send(message);
            return "Bilet ayrıntıları e-posta adresine gönderildi.";
        } catch (AuthenticationFailedException ex) {
            return "Rezervasyon tamam; Gmail girişi reddetti. Gönderici adresini "
                    + "ve uygulama şifresini kontrol et.";
        } catch (MessagingException ex) {
            return "Rezervasyon tamam; Gmail SMTP bağlantısı başarısız oldu. "
                    + "İnternet bağlantısını ve Google hesap ayarlarını kontrol et.";
        } catch (Exception ex) {
            return "Rezervasyon tamam; e-posta hazırlanırken beklenmeyen bir hata oluştu.";
        }
    }

    private static byte[] readPoster(Film film) {
        if (film == null || film.posterPath() == null
                || film.posterPath().isBlank()) return null;
        try (InputStream stream = ReservationEmailService.class
                .getResourceAsStream(film.posterPath())) {
            return stream == null ? null : stream.readAllBytes();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String posterMimeType(Film film) {
        if (film == null || film.posterPath() == null) return "image/jpeg";
        String path = film.posterPath().toLowerCase();
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".gif")) return "image/gif";
        return "image/jpeg";
    }

    private static String posterExtension(String mimeType) {
        return switch (mimeType) {
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
    }

    private static String createHtml(AppUser user, Screening screening,
                                     long reservationId, String seats,
                                     int ticketCount, BigDecimal unitPrice,
                                     BigDecimal total, boolean wednesday,
                                     boolean hasPoster) {
        String title = html(screening.filmTitle());
        String poster = hasPoster
                ? "<img src=\"cid:film-poster\" alt=\"" + title
                    + " film afişi\" width=\"230\" style=\"display:block;width:100%;max-width:230px;height:auto;border-radius:14px;\">"
                : "<div style=\"height:300px;border-radius:14px;background:#28311a;color:#d4e15b;text-align:center;padding:30px 12px;box-sizing:border-box;font-size:22px;font-weight:bold;\">CINEMA<br><br>"
                    + title + "</div>";
        String priceRows = wednesday
                ? "<tr><td style=\"padding:5px 0;color:#aeb2a7;\">Normal fiyat</td><td style=\"padding:5px 0;text-align:right;color:#aeb2a7;text-decoration:line-through;\">"
                    + screening.ticketPrice() + " TL</td></tr>"
                    + "<tr><td style=\"padding:5px 0;color:#d4e15b;\">Halk Günü indirimi</td><td style=\"padding:5px 0;text-align:right;color:#d4e15b;\">%20</td></tr>"
                    + "<tr><td style=\"padding:5px 0;color:#f5f5ef;\">İndirimli bilet</td><td style=\"padding:5px 0;text-align:right;color:#f5f5ef;font-weight:bold;\">"
                    + unitPrice + " TL</td></tr>"
                : "<tr><td style=\"padding:5px 0;color:#aeb2a7;\">Bilet fiyatı</td><td style=\"padding:5px 0;text-align:right;color:#f5f5ef;font-weight:bold;\">"
                    + unitPrice + " TL</td></tr>";

        return """
                <!doctype html><html><body style="margin:0;padding:24px;background:#11130f;font-family:Arial,Helvetica,sans-serif;color:#f5f5ef;">
                <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:760px;margin:0 auto;background:#1d201b;border:1px solid #3b4034;border-radius:18px;overflow:hidden;">
                  <tr><td colspan="2" style="padding:22px 26px;border-bottom:1px solid #34382f;"><span style="color:#c0cf39;font-size:20px;font-weight:bold;letter-spacing:1px;">CINEMA</span><span style="float:right;padding:7px 12px;border-radius:20px;background:#c0cf39;color:#15170f;font-size:12px;font-weight:bold;">BİLETİN HAZIR</span></td></tr>
                  <tr>
                    <td width="270" valign="top" style="padding:24px 12px 24px 24px;">%s</td>
                    <td valign="top" style="padding:24px 26px 24px 12px;">
                      <div style="font-size:26px;font-weight:bold;line-height:1.25;margin:0 0 8px;">✓ &nbsp; Rezervasyon tamamlandı</div>
                      <div style="font-size:14px;line-height:1.6;color:#b9beb2;margin:0 0 18px;">Merhaba %s, koltukların senin için ayrıldı. Bu e-postayı bilet bilgilerin için saklayabilirsin.</div>
                      <div style="display:inline-block;padding:11px 18px;border-radius:24px;background:#c0cf39;color:#15170f;font-size:16px;font-weight:bold;margin-bottom:18px;">Rezervasyon No: #%d</div>
                      <div style="font-size:18px;font-weight:bold;margin:0 0 10px;">Bilet detayları</div>
                      <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="font-size:14px;line-height:1.45;border-collapse:collapse;">
                        <tr><td style="padding:5px 0;color:#aeb2a7;">Film</td><td style="padding:5px 0;color:#f5f5ef;font-weight:bold;">%s</td></tr>
                        <tr><td style="padding:5px 0;color:#aeb2a7;">Sinema</td><td style="padding:5px 0;color:#f5f5ef;font-weight:bold;">%s</td></tr>
                        <tr><td style="padding:5px 0;color:#aeb2a7;">Salon</td><td style="padding:5px 0;color:#f5f5ef;font-weight:bold;">%s</td></tr>
                        <tr><td style="padding:5px 0;color:#aeb2a7;">Tarih ve saat</td><td style="padding:5px 0;color:#f5f5ef;font-weight:bold;">%s</td></tr>
                        <tr><td style="padding:5px 0;color:#aeb2a7;">Koltuklar</td><td style="padding:5px 0;color:#f5f5ef;font-weight:bold;">%s</td></tr>
                        <tr><td style="padding:5px 0;color:#aeb2a7;">Bilet sayısı</td><td style="padding:5px 0;color:#f5f5ef;font-weight:bold;">%d</td></tr>
                        %s
                        <tr><td colspan="2" style="padding-top:10px;border-top:1px solid #3b4034;font-size:17px;font-weight:bold;color:#f5f5ef;">Toplam <span style="float:right;color:#d4e15b;">%s TL</span></td></tr>
                      </table>
                      <div style="font-size:13px;color:#aeb2a7;margin-top:18px;">İyi seyirler!<br>Cinema Bilet Sistemi</div>
                    </td>
                  </tr>
                </table></body></html>
                """.formatted(poster, html(user.fullName()), reservationId,
                title, html(screening.cinemaName()),
                html(screening.auditoriumName()),
                screening.startsAt().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")),
                html(seats), ticketCount, priceRows, total);
    }

    private static String html(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
