package gui;

import main.LibraryChatbot;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class ChatbotFrame extends JFrame {

    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendButton, availableBtn, fineBtn, dueBtn, helpBtn;
    private String userPhone;
    private LibraryChatbot chatbotLogic;

    public ChatbotFrame(String phone) {
        this.userPhone = phone;
        this.chatbotLogic = new LibraryChatbot();

        setTitle(" Library Chatbot Assistant");
        setSize(600, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Arial", Font.PLAIN, 14));
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(chatArea);
        add(scrollPane, BorderLayout.CENTER);

        JPanel inputPanel = new JPanel(new BorderLayout(5, 5));
        inputField = new JTextField();
        sendButton = new JButton("Send");
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        add(inputPanel, BorderLayout.SOUTH);

        JPanel quickPanel = new JPanel(new GridLayout(1, 4, 10, 10));
        availableBtn = new JButton("Available Books");
        fineBtn = new JButton("Check Fine");
        dueBtn = new JButton("Due Dates");
        helpBtn = new JButton("Help");
        quickPanel.add(availableBtn);
        quickPanel.add(fineBtn);
        quickPanel.add(dueBtn);
        quickPanel.add(helpBtn);
        add(quickPanel, BorderLayout.NORTH);

        chatArea.append("Chatbot : Hello! I'm your Library Assistant.\n");
        chatArea.append("I can help with availability, fines, and due reminders.\n");
        chatArea.append("You can also use quick buttons above or type commands below.\n\n");

        sendButton.addActionListener(new SendAction());
        inputField.addActionListener(new SendAction());
        availableBtn.addActionListener(e -> sendPredefined("available"));
        fineBtn.addActionListener(e -> sendPredefined("fine"));
        dueBtn.addActionListener(e -> sendPredefined("due"));
        helpBtn.addActionListener(e -> sendPredefined("help"));
    }

    private class SendAction implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String userText = inputField.getText().trim();
            if (userText.isEmpty()) return;

            appendUserMessage(userText);
            inputField.setText("");

            processChat(userText);
        }
    }

    private void sendPredefined(String cmd) {
        appendUserMessage(cmd);
        processChat(cmd);
    }

    private void appendUserMessage(String text) {
        chatArea.append("You: " + text + "\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void processChat(String userText) {
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() {
                return chatbotLogic.chatbotResponse(userText, userPhone);
            }

            @Override
            protected void done() {
                try {
                    String reply = get();
                    chatArea.append("Chatbot : " + reply + "\n\n");
                    chatArea.setCaretPosition(chatArea.getDocument().getLength());
                } catch (Exception ex) {
                    chatArea.append("Chatbot : Error processing message.\n\n");
                }
            }
        };
        worker.execute();
    }
}
