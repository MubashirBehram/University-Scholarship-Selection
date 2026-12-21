package edu.university.scholarship.chatbot;

import java.util.Locale;

public final class FaqResponder {
    private static final String FALLBACK =
            "I don't have a fixed answer for that question. Please contact the scholarship office for help.";

    private FaqResponder() {
    }

    public static String answer(String question) {
        if (question == null || question.isBlank()) {
            return FALLBACK;
        }

        String text = question.toLowerCase(Locale.ROOT);
        if (text.contains("apply") || text.contains("application")) {
            return "Students do not apply through this website. Scholarship staff identify candidates "
                    + "using university student and result records.";
        }
        if (text.contains("select") || text.contains("criteria") || text.contains("eligib")
                || text.contains("rank")) {
            return "Staff rank students by batch using the configured minimum GPA and scholarship places. "
                    + "Students tied at the cutoff are included in the proposed list for staff review.";
        }
        if (text.contains("email") || text.contains("notification") || text.contains("notify")) {
            return "Award notifications are not active in this version. Staff review proposed candidates "
                    + "before any award is confirmed.";
        }
        if (text.contains("check") || text.contains("payment") || text.contains("collect")) {
            return "Payment-check preparation is not active in this version. Please contact the scholarship "
                    + "office for payment questions.";
        }
        if (text.contains("login") || text.contains("sign in") || text.contains("signin")
                || text.contains("account") || text.contains("register")) {
            return "This portal is for authorized staff. Staff can sign in with their registered account; "
                    + "use the registration page and invitation code to create an account.";
        }
        if (text.contains("contact") || text.contains("support") || text.contains("help")) {
            return "Use the Contact Us page to send a message to the scholarship office.";
        }
        return FALLBACK;
    }
}
