public class TestDB {
    public static void main(String[] args) {
        java.sql.Connection conn = DatabaseConnection.getConnection();
        if (conn != null) {
            System.out.println("Connection works!");
        } else {
            System.out.println("Connection failed.");
        }
    }
}
