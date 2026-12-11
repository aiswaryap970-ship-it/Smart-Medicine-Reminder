import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class App {
    public static void main(String[] args) {
        // Database details
        String url = "jdbc:mysql://localhost:3306/smart_medicine_reminder";
        String user = "root"; // your MySQL username
        String password = "your_password"; // the password you set during MySQL setup

        try {
            // Step 1: Connect to MySQL
            Connection conn = DriverManager.getConnection(url, user, password);
            System.out.println("✅ Connected to Database Successfully!");

            // Step 2: Insert sample data
            String insertQuery = "INSERT INTO medicines (medicine_name, dosage, time, reminder_type, expiry_date) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(insertQuery);
            pstmt.setString(1, "Paracetamol");
            pstmt.setString(2, "1 tablet");
            pstmt.setString(3, "08:00:00");
            pstmt.setString(4, "Notification");
            pstmt.setString(5, "2025-12-31");
            pstmt.executeUpdate();
            System.out.println("💊 Sample medicine added successfully!");

            // Step 3: Retrieve and show data
            String selectQuery = "SELECT * FROM medicines";
            ResultSet rs = conn.createStatement().executeQuery(selectQuery);

            System.out.println("\nMedicine List:");
            while (rs.next()) {
                System.out.println(rs.getInt("id") + ". " +
                        rs.getString("medicine_name") + " - " +
                        rs.getString("dosage") + " at " +
                        rs.getString("time") + " (" +
                        rs.getString("reminder_type") + "), Expiry: " +
                        rs.getString("expiry_date"));
            }

            conn.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
