package main;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;

public class LibraryUserMain {

    // Twilio credentials
    public static final String ACCOUNT_SID = System.getenv("TWILIO_ACCOUNT_SID");
    public static final String AUTH_TOKEN = System.getenv("TWILIO_AUTH_SID");
    public static final String TWILIO_PHONE = System.getenv("TWILIO_PHONE");

    static String currentUserName = null;
    static String currentUserPhone = null;

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int choice;

        updateFinesAndSendReminders();

        do {
            System.out.println("\n--- 📚 Library User Portal ---");
            System.out.println("1. Signup");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Enter your choice: ");
            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1 -> signup(sc);
                case 2 -> login(sc);
                case 3 -> System.out.println("Goodbye!");
                default -> System.out.println("Invalid choice!");
            }
        } while (choice != 3);
    }

    // 📝 Signup
    static void signup(Scanner sc) {
        System.out.println("\n--- 📝 Signup ---");
        System.out.print("Enter your name: ");
        String name = sc.nextLine();
        System.out.print("Enter phone number (without +91): ");
        String phone = sc.nextLine();
        System.out.print("Create password: ");
        String password = sc.nextLine();

        try (Connection con = DBConnection.getConnection()) {
            String q = "INSERT INTO users (name, password, phone) VALUES (?, ?, ?)";
            PreparedStatement ps = con.prepareStatement(q);
            ps.setString(1, name);
            ps.setString(2, password);
            ps.setString(3, phone);
            ps.executeUpdate();
            System.out.println("✅ Signup successful! You can now login.");
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("⚠️ That phone number is already registered!");
        } catch (SQLException e) {
            System.out.println("Error during signup: " + e.getMessage());
        }
    }

    // 🔐 Login
    static void login(Scanner sc) {
        System.out.println("\n--- 🔐 Login ---");
        System.out.print("Enter phone number: ");
        String phone = sc.nextLine();
        System.out.print("Enter password: ");
        String password = sc.nextLine();

        try (Connection con = DBConnection.getConnection()) {
            String q = "SELECT name FROM users WHERE phone=? AND password=?";
            PreparedStatement ps = con.prepareStatement(q);
            ps.setString(1, phone);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                currentUserName = rs.getString("name");
                currentUserPhone = phone;
                System.out.println("✅ Login successful! Welcome, " + currentUserName + ".");
                userMenu(sc);
            } else {
                System.out.println("❌ Invalid credentials. Please try again.");
            }
        } catch (SQLException e) {
            System.out.println("Error during login: " + e.getMessage());
        }
    }

    // 📋 User menu (console fallback; GUI users can skip this)
    static void userMenu(Scanner sc) {
        int choice;
        do {
            System.out.println("\n--- 👤 User Dashboard ---");
            System.out.println("1. View Available Books");
            System.out.println("2. Borrow a Book");
            System.out.println("3. View My Borrowed Books");
            System.out.println("4. Chatbot (available in GUI version)");
            System.out.println("5. Logout");
            System.out.print("Enter your choice: ");
            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1 -> displayBooks();
                case 2 -> borrowBook(sc);
                case 3 -> viewBorrowedBooks();
                case 4 -> System.out.println("💬 Chatbot is available in the GUI version.");
                case 5 -> {
                    System.out.println("👋 Logged out successfully.");
                    currentUserName = null;
                    currentUserPhone = null;
                }
                default -> System.out.println("Invalid choice!");
            }
        } while (choice != 5);
    }

    // 📘 View available books
    static void displayBooks() {
        try (Connection con = DBConnection.getConnection()) {
            String q = "SELECT * FROM books WHERE quantity > 0";
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(q);

            System.out.println("\n--- Available Books ---");
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.println("ID: " + rs.getInt("id") +
                        " | Title: " + rs.getString("title") +
                        " | Author: " + rs.getString("author") +
                        " | Copies: " + rs.getInt("quantity"));
            }

            if (!found)
                System.out.println("No books available.");
        } catch (SQLException e) {
            System.out.println("Error displaying books: " + e.getMessage());
        }
    }

    // 📕 Borrow a book
    static void borrowBook(Scanner sc) {
        if (currentUserName == null || currentUserPhone == null) {
            System.out.println("⚠️ Please login first!");
            return;
        }

        System.out.print("Enter the title of the book: ");
        String bookTitle = sc.nextLine();
        System.out.print("Enter number of days you want to borrow: ");
        int days = sc.nextInt();
        sc.nextLine();

        try (Connection con = DBConnection.getConnection()) {
            String checkBook = "SELECT quantity FROM books WHERE title = ? AND quantity > 0";
            PreparedStatement ps1 = con.prepareStatement(checkBook);
            ps1.setString(1, bookTitle);
            ResultSet rs = ps1.executeQuery();

            if (!rs.next()) {
                System.out.println("Sorry, that book is not available!");
                return;
            }

            int available = rs.getInt("quantity");

            String insertBooking = "INSERT INTO bookings (username, phone, book_title, booking_date, days, fine) VALUES (?, ?, ?, ?, ?, 0)";
            PreparedStatement ps2 = con.prepareStatement(insertBooking);
            ps2.setString(1, currentUserName);
            ps2.setString(2, currentUserPhone);
            ps2.setString(3, bookTitle);
            ps2.setDate(4, Date.valueOf(LocalDate.now()));
            ps2.setInt(5, days);
            ps2.executeUpdate();

            String updateQuantity = "UPDATE books SET quantity = quantity - 1 WHERE title = ?";
            PreparedStatement ps3 = con.prepareStatement(updateQuantity);
            ps3.setString(1, bookTitle);
            ps3.executeUpdate();

            System.out.println("✅ Book borrowed successfully! Remaining: " + (available - 1));
            sendSMS(currentUserPhone, "Hi " + currentUserName + ", you borrowed \"" + bookTitle +
                    "\" today. Please return within " + days + " days.");

        } catch (SQLException e) {
            System.out.println("Error borrowing book: " + e.getMessage());
        }
    }

    // 📗 View borrowed books
    static void viewBorrowedBooks() {
        if (currentUserPhone == null) {
            System.out.println("⚠️ Please login first!");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            String q = "SELECT * FROM bookings WHERE phone = ?";
            PreparedStatement ps = con.prepareStatement(q);
            ps.setString(1, currentUserPhone);
            ResultSet rs = ps.executeQuery();

            System.out.println("\n--- Your Borrowed Books ---");
            boolean found = false;
            while (rs.next()) {
                found = true;
                LocalDate borrowDate = rs.getDate("booking_date").toLocalDate();
                int days = rs.getInt("days");
                LocalDate dueDate = borrowDate.plusDays(days);
                int fine = rs.getInt("fine");

                System.out.println("Book: " + rs.getString("book_title") +
                        " | Borrowed: " + borrowDate +
                        " | Due: " + dueDate +
                        " | Fine: ₹" + fine);
            }

            if (!found)
                System.out.println("You haven't borrowed any books.");
        } catch (SQLException e) {
            System.out.println("Error fetching borrowed books: " + e.getMessage());
        }
    }

    // 🔔 Update fines and send reminders
    static void updateFinesAndSendReminders() {
        try (Connection con = DBConnection.getConnection()) {
            String query = "SELECT * FROM bookings";
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(query);

            while (rs.next()) {
                int id = rs.getInt("id");
                String phone = rs.getString("phone");
                String bookTitle = rs.getString("book_title");
                LocalDate borrowDate = rs.getDate("booking_date").toLocalDate();
                int days = rs.getInt("days");
                LocalDate dueDate = borrowDate.plusDays(days);
                LocalDate today = LocalDate.now();

                if (today.isAfter(dueDate)) {
                    long overdueDays = ChronoUnit.DAYS.between(dueDate, today);
                    int fine = (int) (overdueDays * 10);

                    PreparedStatement ps = con.prepareStatement("UPDATE bookings SET fine = ? WHERE id = ?");
                    ps.setInt(1, fine);
                    ps.setInt(2, id);
                    ps.executeUpdate();

                    sendSMS(phone, "⚠️ Reminder: \"" + bookTitle + "\" is overdue by " +
                            overdueDays + " days. Fine: ₹" + fine);
                }
            }
        } catch (SQLException e) {
            System.out.println("Error updating fines: " + e.getMessage());
        }
    }

    // 📩 Send SMS via Twilio
    static void sendSMS(String phone, String text) {
        try {
            Twilio.init(ACCOUNT_SID, AUTH_TOKEN);
            Message.creator(
                    new PhoneNumber("+91" + phone),
                    new PhoneNumber(TWILIO_PHONE),
                    text
            ).create();
            System.out.println("📩 SMS sent to " + phone);
        } catch (Exception e) {
            System.out.println("⚠️ Failed to send SMS: " + e.getMessage());
        }
    }
}
