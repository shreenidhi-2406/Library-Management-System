package gui;

import main.DBConnection;
import main.LibraryUserMain;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class SignupFrame extends JFrame {
    JTextField nameField, phoneField;
    JPasswordField passField;
    JButton signupBtn, backBtn;
    JLabel messageLabel;

    public SignupFrame() {
        setTitle("Library Signup");
        setSize(400, 300);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(5, 2, 10, 10));

        add(new JLabel("Name:"));
        nameField = new JTextField();
        add(nameField);

        add(new JLabel("Phone:"));
        phoneField = new JTextField();
        add(phoneField);

        add(new JLabel("Password:"));
        passField = new JPasswordField();
        add(passField);

        messageLabel = new JLabel("", SwingConstants.CENTER);
        add(messageLabel);

        signupBtn = new JButton("Sign Up");
        backBtn = new JButton("Back to Login");
        add(signupBtn);
        add(backBtn);

        signupBtn.addActionListener(e -> signupAction());
        backBtn.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });
    }

    private void signupAction() {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String password = new String(passField.getPassword()).trim();

        if (name.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            messageLabel.setText("All fields are required!");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            String q = "INSERT INTO users (name, password, phone) VALUES (?, ?, ?)";
            PreparedStatement ps = con.prepareStatement(q);
            ps.setString(1, name);
            ps.setString(2, password);
            ps.setString(3, phone);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Signup successful! Please login.");
            new LoginFrame().setVisible(true);
            dispose();
        } catch (SQLIntegrityConstraintViolationException e) {
            messageLabel.setText("Phone already registered!");
        } catch (SQLException e) {
            messageLabel.setText("Error: " + e.getMessage());
        }
    }
}
