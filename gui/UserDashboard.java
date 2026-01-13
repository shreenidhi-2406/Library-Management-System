package gui;

import main.DBConnection;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.time.LocalDate;

public class UserDashboard extends JFrame {

    private String userName;
    private String userPhone;

    private JButton viewBooksBtn, borrowBookBtn, viewBorrowedBtn, chatbotBtn, logoutBtn;
    private JTextArea outputArea;

    public UserDashboard(String name, String phone) {
        this.userName = name;
        this.userPhone = phone;

        setTitle(" Library Dashboard - " + name);
        setSize(700, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JLabel welcome = new JLabel("Welcome, " + name + "!", SwingConstants.CENTER);
        welcome.setFont(new Font("Arial", Font.BOLD, 18));
        add(welcome, BorderLayout.NORTH);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 5, 10, 10));
        viewBooksBtn = new JButton("View Books");
        borrowBookBtn = new JButton("Borrow Book");
        viewBorrowedBtn = new JButton("My Borrowed");
        chatbotBtn = new JButton("Chatbot");
        logoutBtn = new JButton("Logout");

        buttonPanel.add(viewBooksBtn);
        buttonPanel.add(borrowBookBtn);
        buttonPanel.add(viewBorrowedBtn);
        buttonPanel.add(chatbotBtn);
        buttonPanel.add(logoutBtn);

        add(buttonPanel, BorderLayout.NORTH);

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        JScrollPane scroll = new JScrollPane(outputArea);
        add(scroll, BorderLayout.CENTER);

        viewBooksBtn.addActionListener(e -> displayBooks());
        borrowBookBtn.addActionListener(e -> borrowBook());
        viewBorrowedBtn.addActionListener(e -> viewBorrowedBooks());
        chatbotBtn.addActionListener(e -> openChatbot());
        logoutBtn.addActionListener(e -> logout());
    }

    private void displayBooks() {
        try (Connection con = DBConnection.getConnection()) {
            String sql = "SELECT * FROM books WHERE quantity > 0";
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(sql);

            StringBuilder sb = new StringBuilder("\n--- Available Books ---\n\n");
            boolean found = false;
            while (rs.next()) {
                found = true;
                sb.append("ID: ").append(rs.getInt("id"))
                  .append(" | Title: ").append(rs.getString("title"))
                  .append(" | Author: ").append(rs.getString("author"))
                  .append(" | Copies: ").append(rs.getInt("quantity"))
                  .append("\n");
            }
            if (!found) sb.append("No books available right now.\n");

            outputArea.setText(sb.toString());
        } catch (SQLException e) {
            outputArea.setText(" Error displaying books: " + e.getMessage());
        }
    }

    private void borrowBook() {
        String title = JOptionPane.showInputDialog(this, "Enter book title to borrow:");
        if (title == null || title.isBlank()) return;

        String daysStr = JOptionPane.showInputDialog(this, "How many days do you want to borrow?");
        if (daysStr == null || daysStr.isBlank()) return;
        int days;

        try {
            days = Integer.parseInt(daysStr);
            if (days <= 0) {
                outputArea.setText(" Number of days must be positive.");
                return;
            }
        } catch (NumberFormatException ex) {
            outputArea.setText(" Invalid number format for days.");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            String check = "SELECT quantity FROM books WHERE title = ? AND quantity > 0";
            PreparedStatement ps = con.prepareStatement(check);
            ps.setString(1, title);
            ResultSet rs = ps.executeQuery();

            if (!rs.next()) {
                outputArea.setText(" Sorry, that book is not available!");
                return;
            }

            int available = rs.getInt("quantity");

            String insert = "INSERT INTO bookings (username, phone, book_title, booking_date, days, fine) VALUES (?, ?, ?, ?, ?, 0)";
            PreparedStatement ps2 = con.prepareStatement(insert);
            ps2.setString(1, userName);
            ps2.setString(2, userPhone);
            ps2.setString(3, title);
            ps2.setDate(4, Date.valueOf(LocalDate.now()));
            ps2.setInt(5, days);
            ps2.executeUpdate();

            String update = "UPDATE books SET quantity = quantity - 1 WHERE title = ?";
            PreparedStatement ps3 = con.prepareStatement(update);
            ps3.setString(1, title);
            ps3.executeUpdate();

            outputArea.setText(" Book borrowed successfully!\nRemaining copies: " + (available - 1));

        } catch (SQLException e) {
            outputArea.setText(" Error borrowing book: " + e.getMessage());
        }
    }

    private void viewBorrowedBooks() {
        try (Connection con = DBConnection.getConnection()) {
            String q = "SELECT * FROM bookings WHERE phone = ?";
            PreparedStatement ps = con.prepareStatement(q);
            ps.setString(1, userPhone);
            ResultSet rs = ps.executeQuery();

            StringBuilder sb = new StringBuilder("\n--- Your Borrowed Books ---\n\n");
            boolean found = false;
            while (rs.next()) {
                found = true;
                sb.append("Book: ").append(rs.getString("book_title"))
                  .append(" | Borrowed: ").append(rs.getDate("booking_date"))
                  .append(" | Days: ").append(rs.getInt("days"))
                  .append(" | Fine: ₹").append(rs.getInt("fine"))
                  .append("\n");
            }
            if (!found) sb.append("You haven’t borrowed any books yet.\n");

            outputArea.setText(sb.toString());
        } catch (SQLException e) {
            outputArea.setText(" Error fetching borrowed books: " + e.getMessage());
        }
    }

    private void openChatbot() {
        ChatbotFrame chatbotFrame = new ChatbotFrame(userPhone);
        chatbotFrame.setVisible(true);
    }

    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to logout?",
                "Logout",
                JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            new LoginFrame().setVisible(true);
            dispose();
        }
    }
}
