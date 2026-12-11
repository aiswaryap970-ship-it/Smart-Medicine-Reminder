
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class LoginPage extends JFrame implements ActionListener {
    // Components
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton, registerButton;

    public LoginPage() {
        // Frame settings
        setTitle("Smart Medicine Reminder - Login");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(null);
        setLocationRelativeTo(null); // Center the window

        // Title label
        JLabel titleLabel = new JLabel("Smart Medicine Reminder");
        titleLabel.setBounds(60, 20, 300, 30);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        add(titleLabel);

        // Username label + field
        JLabel userLabel = new JLabel("Username:");
        userLabel.setBounds(50, 80, 100, 25);
        add(userLabel);

        usernameField = new JTextField();
        usernameField.setBounds(150, 80, 180, 25);
        add(usernameField);

        // Password label + field
        JLabel passLabel = new JLabel("Password:");
        passLabel.setBounds(50, 120, 100, 25);
        add(passLabel);

        passwordField = new JPasswordField();
        passwordField.setBounds(150, 120, 180, 25);
        add(passwordField);

        // Login button
        loginButton = new JButton("Login");
        loginButton.setBounds(80, 180, 100, 30);
        loginButton.addActionListener(this);
        add(loginButton);

        // Register button
        registerButton = new JButton("Register");
        registerButton.setBounds(200, 180, 100, 30);
        registerButton.addActionListener(this);
        add(registerButton);

        setVisible(true);
    }

    // Button action
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == loginButton) {
            String username = usernameField.getText();
            String password = new String(passwordField.getPassword());

            if (checkLogin(username, password)) {
                JOptionPane.showMessageDialog(this, "Login successful!");
                MedicineReminder medicinePage = new MedicineReminder();
                medicinePage.setVisible(true);
                this.dispose(); // closes login window

            } else {
                JOptionPane.showMessageDialog(this, "Invalid username or password");
            }
        } else if (e.getSource() == registerButton) {
            new RegisterPage(); // open registration window
            this.dispose(); // close login window
        }

    }

    private boolean checkLogin(String username, String password) {
        try {
            // Get the database connection
            Connection con = DatabaseConnection.getConnection();

            // SQL query to check if username and password exist
            String query = "SELECT * FROM users WHERE username=? AND password=?";
            PreparedStatement ps = con.prepareStatement(query);
            ps.setString(1, username);
            ps.setString(2, password);

            ResultSet rs = ps.executeQuery();

            // If a record exists, login is successful
            return rs.next();
        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public static void main(String[] args) {
        new LoginPage();
    }
}
