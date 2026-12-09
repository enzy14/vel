import java.sql.*;
public class TestDB {
    public static void main(String[] a) throws Exception {
        String pw = System.getenv("DB_PASS") == null ? "" : System.getenv("DB_PASS");
        String url = "jdbc:mysql://localhost:3306/velora_mart?useSSL=false&allowPublicKeyRetrieval=true";
        try (Connection c = DriverManager.getConnection(url, "root", pw)) {
            ResultSet r = c.createStatement().executeQuery("SELECT COUNT(*) FROM Product");
            r.next();
            System.out.println("Connected! Products: " + r.getInt(1));
        }
    }
}