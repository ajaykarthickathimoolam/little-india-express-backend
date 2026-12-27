package com.littleindiaexpress.shared.application.messaging;

import org.springframework.web.util.HtmlUtils;

/**
 * The one branded page every customer email uses. Tables and inline styles are deliberate:
 * Gmail and Outlook ignore most other CSS.
 */
public final class EmailLayout {

    /** The logo travels inside the email, so it shows even when the store site is unreachable. */
    public static final String LOGO_CONTENT_ID = "lie-logo";
    public static final String LOGO_RESOURCE = "email/logo.jpg";

    private static final String FONT = "font-family:Arial,Helvetica,sans-serif;";

    private EmailLayout() {
    }

    public enum Tone {
        GOOD("#E8F5EC", "#146C30"),
        PROBLEM("#FDECEC", "#B91C1C");

        private final String background;
        private final String text;

        Tone(String background, String text) {
            this.background = background;
            this.text = text;
        }
    }

    public record Button(String label, String url) {
    }

    /**
     * @param cardHtml ready-made HTML, so callers must {@link #escape} any customer or product text in it; may be empty
     * @param button   null for no button
     */
    public static String render(
            String storeUrl,
            Tone tone,
            String status,
            String heading,
            String message,
            String cardHtml,
            Button button
    ) {
        String store = trimTrailingSlash(storeUrl);
        return PAGE
                .replace("{{heading}}", escape(heading))
                .replace("{{status}}", escape(status))
                .replace("{{statusBackground}}", tone.background)
                .replace("{{statusText}}", tone.text)
                .replace("{{contactUrl}}", escape(store + "/contact"))
                .replace("{{faqsUrl}}", escape(store + "/faqs"))
                .replace("{{button}}", button == null ? "" : button(button))
                .replace("{{card}}", cardHtml.isEmpty() ? "" : card(cardHtml))
                .replace("{{message}}", escape(message));
    }

    public static String escape(String value) {
        return value == null ? "" : HtmlUtils.htmlEscape(value, "UTF-8");
    }

    public static String trimTrailingSlash(String url) {
        return url == null ? "" : url.trim().replaceAll("/+$", "");
    }

    private static String card(String content) {
        return """
                <tr><td class="px" style="padding:24px 40px 0;">
                <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="#F6F7FB" style="background-color:#F6F7FB;border-radius:12px;">
                <tr><td style="padding:20px 24px;">
                """ + content + """
                </td></tr></table>
                </td></tr>
                """;
    }

    private static String button(Button button) {
        return """
                <tr><td class="px" style="padding:28px 40px 0;">
                <table role="presentation" cellpadding="0" cellspacing="0" border="0">
                <tr><td bgcolor="#F15A24" style="background-color:#F15A24;border-radius:10px;">
                <a href="%s" style="display:inline-block;padding:15px 32px;%sfont-size:17px;font-weight:bold;line-height:20px;color:#FFFFFF;text-decoration:none;">%s</a>
                </td></tr></table>
                </td></tr>
                """.formatted(escape(button.url()), FONT, escape(button.label()));
    }

    private static final String PAGE = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <meta name="color-scheme" content="light">
            <title>{{heading}}</title>
            <style>
            @media only screen and (max-width:620px) {
              .outer { padding: 0 !important; }
              .page { border-radius: 0 !important; }
              .px { padding-left: 20px !important; padding-right: 20px !important; }
              .heading { font-size: 28px !important; line-height: 34px !important; }
            }
            </style>
            </head>
            <body style="margin:0;padding:0;background-color:#E9ECF3;">
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="#E9ECF3" style="background-color:#E9ECF3;">
            <tr><td class="outer" align="center" style="padding:32px 12px;">
            <!--[if mso]><table role="presentation" width="600" cellpadding="0" cellspacing="0" border="0"><tr><td><![endif]-->
            <table role="presentation" class="page" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="#FFFFFF" style="max-width:600px;background-color:#FFFFFF;border-radius:16px;overflow:hidden;">
            <tr><td class="px" bgcolor="#0B1F4A" style="background-color:#0B1F4A;padding:28px 40px;">
            <table role="presentation" cellpadding="0" cellspacing="0" border="0">
            <tr><td bgcolor="#FFFFFF" style="background-color:#FFFFFF;border-radius:12px;padding:8px 12px;">
            <img src="cid:lie-logo" width="116" height="100" alt="Little India Express" style="display:block;width:116px;height:100px;border:0;font-family:Arial,Helvetica,sans-serif;font-size:15px;font-weight:bold;color:#0B1F4A;">
            </td></tr></table>
            </td></tr>
            <tr><td style="font-size:0;line-height:0;">
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0"><tr>
            <td width="33%" height="5" bgcolor="#FF9933" style="height:5px;background-color:#FF9933;font-size:0;line-height:0;">&nbsp;</td>
            <td width="34%" height="5" bgcolor="#FFFFFF" style="height:5px;background-color:#FFFFFF;font-size:0;line-height:0;">&nbsp;</td>
            <td width="33%" height="5" bgcolor="#138808" style="height:5px;background-color:#138808;font-size:0;line-height:0;">&nbsp;</td>
            </tr></table>
            </td></tr>
            <tr><td height="8" bgcolor="#0B1F4A" style="height:8px;background-color:#0B1F4A;font-size:0;line-height:0;">&nbsp;</td></tr>
            <tr><td class="px" style="padding:32px 40px 0;">
            <span style="display:inline-block;padding:6px 12px;border-radius:999px;background-color:{{statusBackground}};font-family:Arial,Helvetica,sans-serif;font-size:14px;font-weight:bold;line-height:18px;color:{{statusText}};">{{status}}</span>
            <h1 class="heading" style="margin:14px 0 0;font-family:Arial,Helvetica,sans-serif;font-size:36px;font-weight:bold;line-height:42px;color:#0B1F4A;">{{heading}}</h1>
            <p style="margin:14px 0 0;font-family:Arial,Helvetica,sans-serif;font-size:16px;line-height:25px;color:#1A1C19;">{{message}}</p>
            </td></tr>
            {{card}}
            {{button}}
            <tr><td class="px" style="padding:36px 40px 32px;">
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0"><tr>
            <td style="border-top:1px solid #E4E7EE;padding-top:20px;font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:22px;color:#5C6470;">
            Little India Express<br>
            <a href="{{contactUrl}}" style="color:#0B1F4A;">Contact us</a> &nbsp;&nbsp; <a href="{{faqsUrl}}" style="color:#0B1F4A;">FAQs</a>
            </td></tr></table>
            </td></tr>
            </table>
            <!--[if mso]></td></tr></table><![endif]-->
            </td></tr></table>
            </body>
            </html>
            """;
}
