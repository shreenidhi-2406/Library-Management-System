package gui;

import main.DBConnection;
import main.LibraryUserMain;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class LoginFrame extends JFrame {

    JTextField phoneField;
    JPasswordField passwordField;
    JButton loginBtn, signupBtn;
    JLabel messageLabel;

    public LoginFrame() {
        setTitle("Library Login");
        setSize(400, 250);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new GridLayout(5, 1, 10, 10));

        JLabel lblPhone = new JLabel("Phone:");
        phoneField = new JTextField();

        JLabel lblPass = new JLabel("Password:");
        passwordField = new JPasswordField();

        messageLabel = new JLabel("", SwingConstants.CENTER);
        messageLabel.setForeground(Color.RED);

        loginBtn = new JButton("Login");
        signupBtn = new JButton("Signup");

        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 10));
        panel.add(lblPhone);
        panel.add(phoneField);
        panel.add(lblPass);
        panel.add(passwordField);

        JPanel btnPanel = new JPanel();
        btnPanel.add(loginBtn);
        btnPanel.add(signupBtn);

        add(panel);
        add(messageLabel);
        add(btnPanel);

        loginBtn.addActionListener(e -> loginAction());
        signupBtn.addActionListener(e -> {
            new SignupFrame().setVisible(true);
            dispose();
        });
    }

    private void loginAction() {
        String phone = phoneField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        try (Connection con = DBConnection.getConnection()) {
            String q = "SELECT name FROM users WHERE phone=? AND password=?";
            PreparedStatement ps = con.prepareStatement(q);
            ps.setString(1, phone);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                String name = rs.getString("name");
                JOptionPane.showMessageDialog(this, "Welcome " + name + "!");
                new UserDashboard(name, phone).setVisible(true);
                dispose();
            } else {
                messageLabel.setText("Invalid phone or password!");
            }
        } catch (SQLException e) {
            messageLabel.setText("Database error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
