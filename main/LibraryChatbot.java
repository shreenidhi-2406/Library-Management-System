package main;

import java.sql.*;
import java.time.LocalDate;
import java.util.Locale;

public class LibraryChatbot {

    /**
     * Chatbot response logic — no console I/O.
     * It receives a message (userInput) and user phone, then replies as text.
     */
    public String chatbotResponse(String userInput, String phone) {
        if (userInput == null || userInput.trim().isEmpty())
            return "Please type something. Type 'help' for available commands.";

        userInput = userInput.trim();
        String lower = userInput.toLowerCase(Locale.ROOT);

        try (Connection con = DBConnection.getConnection()) {

            // 🔹 Check book availability
            if (lower.contains("available") || lower.contains("availability") || lower.startsWith("is ")) {
                String bookName = extractBookNameForAvailability(userInput);
                if (bookName == null || bookName.isBlank()) {
                    return "To check availability, type: 'available <book name>' (e.g. available The Alchemist).";
                }

                String sql = "SELECT title, quantity FROM books WHERE title LIKE ? LIMIT 10";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, "%" + bookName + "%");
                    ResultSet rs = ps.executeQuery();

                    StringBuilder sb = new StringBuilder();
                    boolean found = false;
                    while (rs.next()) {
                        found = true;
                        sb.append(rs.getString("title"))
                          .append(" — copies available: ")
                          .append(rs.getInt("quantity"))
                          .append("\n");
                    }

                    if (found) return sb.toString().trim();
                    return "Sorry, no books found matching \"" + bookName + "\".";
                }
            }

            // 🔹 Check fine
            if (lower.contains("fine") || lower.contains("fines")) {
                String sql = "SELECT COALESCE(SUM(fine),0) AS totalFine FROM bookings WHERE phone = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, phone);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        int fine = rs.getInt("totalFine");
                        if (fine == 0)
                            return "You currently have no fines. ✅";
                        else
                            return "Your total fine is ₹" + fine + ". Please clear it soon.";
                    }
                }
                return "Could not retrieve fine details.";
            }

            // 🔹 Check due dates
            if (lower.contains("due") || lower.contains("return") || lower.contains("date")) {
                String sql = "SELECT book_title, booking_date, days FROM bookings WHERE phone = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, phone);
                    ResultSet rs = ps.executeQuery();
                    StringBuilder sb = new StringBuilder("Your borrowed books and due dates:\n\n");
                    boolean any = false;

                    while (rs.next()) {
                        any = true;
                        LocalDate borrowed = rs.getDate("booking_date").toLocalDate();
                        int days = rs.getInt("days");
                        LocalDate dueDate = borrowed.plusDays(days);
                        sb.append("📘 ").append(rs.getString("book_title"))
                          .append(" | Borrowed: ").append(borrowed)
                          .append(" | Due: ").append(dueDate)
                          .append("\n");
                    }

                    if (!any) return "You haven’t borrowed any books right now.";
                    return sb.toString().trim();
                }
            }

            // 🔹 Help command
            if (lower.equals("help") || lower.contains("help")) {
                return """
                        📖 Available Commands:
                        1️⃣ available <book name> — check if a book is available
                        2️⃣ fine — check your total fines
                        3️⃣ due — view your borrowed books and due dates
                        4️⃣ help — show this help message
                        Example: available The Alchemist
                        """;
            }

            // 🔹 Handle phrases like "is <book> available?"
            if (lower.startsWith("is ") && lower.contains("available")) {
                String bookName = userInput.replaceFirst("(?i)is ", "")
                        .replaceFirst("(?i) available\\??", "").trim();
                if (!bookName.isEmpty()) {
                    String sql = "SELECT title, quantity FROM books WHERE title LIKE ? LIMIT 1";
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setString(1, "%" + bookName + "%");
                        ResultSet rs = ps.executeQuery();
                        if (rs.next()) {
                            int qty = rs.getInt("quantity");
                            if (qty > 0)
                                return "Yes, \"" + rs.getString("title") + "\" is available (" + qty + " copies).";
                            else
                                return "That book is currently unavailable.";
                        }
                    }
                }
                return "Please mention the book name, e.g. 'Is Harry Potter available?'";
            }

            // 🔹 Default fallback
            return "I didn’t understand that. Type 'help' to see what I can do.";

        } catch (SQLException e) {
            return "⚠️ Database error: " + e.getMessage();
        }
    }

    /**
     * Extracts a possible book name from user input.
     */
    private String extractBookNameForAvailability(String input) {
        String lower = input.toLowerCase();
        if (lower.contains("available")) {
            String[] parts = input.split("(?i)available", 2);
            if (parts.length > 1) {
                String candidate = parts[1].trim().replaceAll("[\"'?:!]+$", "");
                if (!candidate.isEmpty()) return candidate;
            }
        }
        if (lower.startsWith("is ") && lower.endsWith(" available")) {
            String candidate = input.replaceAll("(?i)is|available", "").trim();
            if (!candidate.isEmpty()) return candidate;
        }
        return null;
    }
}
