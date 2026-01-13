package gui;

import main.DBConnection;
import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

import javax.swing.*;
import java.awt.*;
import java.sql.*;

public class AdminDashboard extends JFrame {

    private JTextArea outputArea;

    private static final String ACCOUNT_SID = System.getenv("TWILIO_ACCOUNT_SID");
    private static final String AUTH_TOKEN = System.getenv("TWILIO_AUTH_SID");
    private static final String TWILIO_PHONE =System.getenv("TWILIO_PHONE");

    public AdminDashboard() {
        setTitle("📘 Library Admin Dashboard");
        setSize(800, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JLabel title = new JLabel("Library Management - Admin Panel", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 20));
        add(title, BorderLayout.NORTH);

        JPanel topPanel = new JPanel(new GridLayout(1, 6, 10, 10));
        String[] btnNames = {"Add", "Delete", "Display", "Search", "Borrowed", "Return"};
        JButton[] buttons = new JButton[btnNames.length];

        for (int i = 0; i < btnNames.length; i++) {
            buttons[i] = new JButton(btnNames[i]);
            topPanel.add(buttons[i]);
        }

        JButton logoutBtn = new JButton("Logout");
        topPanel.add(logoutBtn);
        add(topPanel, BorderLayout.NORTH);

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        add(new JScrollPane(outputArea), BorderLayout.CENTER);

        buttons[0].addActionListener(e -> addBook());
        buttons[1].addActionListener(e -> deleteBook());
        buttons[2].addActionListener(e -> displayBooks());
        buttons[3].addActionListener(e -> searchBook());
        buttons[4].addActionListener(e -> viewBorrowed());
        buttons[5].addActionListener(e -> returnBook());
        logoutBtn.addActionListener(e -> logout());
    }

    private void addBook() {
        try (Connection con = DBConnection.getConnection()) {
            int id = Integer.parseInt(JOptionPane.showInputDialog(this, "Book ID:"));
            String title = JOptionPane.showInputDialog(this, "Book Title:");
            String author = JOptionPane.showInputDialog(this, "Author:");
            int qty = Integer.parseInt(JOptionPane.showInputDialog(this, "Quantity:"));

            String check = "SELECT * FROM books WHERE id=?";
            PreparedStatement ps = con.prepareStatement(check);
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                PreparedStatement upd = con.prepareStatement("UPDATE books SET quantity=quantity+? WHERE id=?");
                upd.setInt(1, qty);
                upd.setInt(2, id);
                upd.executeUpdate();
                outputArea.setText(" Quantity updated for existing book!");
            } else {
                PreparedStatement ins = con.prepareStatement("INSERT INTO books VALUES(?,?,?,?)");
                ins.setInt(1, id);
                ins.setString(2, title);
                ins.setString(3, author);
                ins.setInt(4, qty);
                ins.executeUpdate();
                outputArea.setText(" New book added!");
            }
        } catch (Exception e) {
            outputArea.setText(" " + e.getMessage());
        }
    }

    private void deleteBook() {
        try (Connection con = DBConnection.getConnection()) {
            int id = Integer.parseInt(JOptionPane.showInputDialog(this, "Enter Book ID to delete:"));
            PreparedStatement ps = con.prepareStatement("DELETE FROM books WHERE id=?");
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            outputArea.setText(rows > 0 ? " Book deleted!" : " Book not found.");
        } catch (Exception e) {
            outputArea.setText(" " + e.getMessage());
        }
    }

    private void displayBooks() {
        try (Connection con = DBConnection.getConnection()) {
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM books");

            StringBuilder sb = new StringBuilder("--- All Books ---\n\n");
            while (rs.next()) {
                sb.append(rs.getInt("id")).append(" | ")
                  .append(rs.getString("title")).append(" | ")
                  .append(rs.getString("author")).append(" | Qty: ")
                  .append(rs.getInt("quantity")).append("\n");
            }
            outputArea.setText(sb.toString());
        } catch (Exception e) {
            outputArea.setText(" " + e.getMessage());
        }
    }

    private void searchBook() {
        try (Connection con = DBConnection.getConnection()) {
            String keyword = JOptionPane.showInputDialog(this, "Enter Book ID or Title:");
            PreparedStatement ps = con.prepareStatement("SELECT * FROM books WHERE id=? OR title LIKE ?");
            try {
                ps.setInt(1, Integer.parseInt(keyword));
            } catch (NumberFormatException ex) {
                ps.setInt(1, -1);
            }
            ps.setString(2, "%" + keyword + "%");
            ResultSet rs = ps.executeQuery();

            StringBuilder sb = new StringBuilder("--- Search Results ---\n\n");
            while (rs.next()) {
                sb.append(rs.getInt("id")).append(" | ")
                  .append(rs.getString("title")).append(" | ")
                  .append(rs.getString("author")).append(" | Qty: ")
                  .append(rs.getInt("quantity")).append("\n");
            }
            outputArea.setText(sb.length() > 25 ? sb.toString() : "⚠️ No book found!");
        } catch (Exception e) {
            outputArea.setText(" " + e.getMessage());
        }
    }

    private void viewBorrowed() {
        try (Connection con = DBConnection.getConnection()) {
            ResultSet rs = con.createStatement().executeQuery("SELECT * FROM bookings");
            StringBuilder sb = new StringBuilder("--- Borrowed Books ---\n\n");
            while (rs.next()) {
                sb.append(rs.getString("username")).append(" | ")
                  .append(rs.getString("book_title")).append(" | ")
                  .append(rs.getDate("booking_date")).append(" | Fine: ₹")
                  .append(rs.getInt("fine")).append("\n");
            }
            outputArea.setText(sb.toString());
        } catch (Exception e) {
            outputArea.setText(" " + e.getMessage());
        }
    }

    private void returnBook() {
        try (Connection con = DBConnection.getConnection()) {
            String phone = JOptionPane.showInputDialog(this, "Enter User Phone:");
            String title = JOptionPane.showInputDialog(this, "Enter Book Title:");
            if (phone == null || title == null) return;

            PreparedStatement sel = con.prepareStatement("SELECT * FROM bookings WHERE phone=? AND book_title=?");
            sel.setString(1, phone);
            sel.setString(2, title);
            ResultSet rs = sel.executeQuery();

            if (!rs.next()) {
                outputArea.setText(" No such borrowed record found!");
                return;
            }

            int fine = rs.getInt("fine");
            String user = rs.getString("username");

            // Update book quantity
            PreparedStatement upd = con.prepareStatement("UPDATE books SET quantity=quantity+1 WHERE title=?");
            upd.setString(1, title);
            upd.executeUpdate();

            // Delete booking record
            PreparedStatement del = con.prepareStatement("DELETE FROM bookings WHERE phone=? AND book_title=?");
            del.setString(1, phone);
            del.setString(2, title);
            del.executeUpdate();

            // Notify user via SMS
            sendSMS(phone, " Thank you " + user + " for returning \"" + title + "\". "
                    + (fine > 0 ? "Fine: ₹" + fine + "." : "No fine pending.") + " Visit again!");

            outputArea.setText(" " + user + " has returned \"" + title + "\" successfully!");
        } catch (Exception e) {
            outputArea.setText(" Error returning book: " + e.getMessage());
        }
    }

    private void sendSMS(String phone, String msg) {
        try {
            Twilio.init(ACCOUNT_SID, AUTH_TOKEN);
            Message.creator(new PhoneNumber("+91" + phone), new PhoneNumber(TWILIO_PHONE), msg).create();
        } catch (Exception e) {
            outputArea.append("\n SMS failed: " + e.getMessage());
        }
    }

    private void logout() {
        new AdminLoginFrame().setVisible(true);
        dispose();
    }
}
