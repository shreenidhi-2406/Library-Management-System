package gui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class AdminLoginFrame extends JFrame {

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginBtn, backBtn;
    private JLabel messageLabel;

    public AdminLoginFrame() {
        setTitle(" Admin Login");
        setSize(400, 250);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new GridLayout(5, 1, 10, 10));

        JPanel panel = new JPanel(new GridLayout(2, 2, 10, 10));
        panel.add(new JLabel("Username:"));
        usernameField = new JTextField();
        panel.add(usernameField);
        panel.add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        panel.add(passwordField);
        add(panel);

        messageLabel = new JLabel("", SwingConstants.CENTER);
        messageLabel.setForeground(Color.RED);
        add(messageLabel);

        JPanel btnPanel = new JPanel();
        loginBtn = new JButton("Login");
        backBtn = new JButton("Exit");
        btnPanel.add(loginBtn);
        btnPanel.add(backBtn);
        add(btnPanel);

        loginBtn.addActionListener(new LoginAction());
        backBtn.addActionListener(e -> System.exit(0));
    }

    private class LoginAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();

            if (username.equals("admin") && password.equals("admin123")) {
                JOptionPane.showMessageDialog(AdminLoginFrame.this, "Welcome, Admin!");
                new AdminDashboard().setVisible(true);
                dispose();
            } else {
                messageLabel.setText(" Invalid credentials!");
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdminLoginFrame().setVisible(true));
    }
}
