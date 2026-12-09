//import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
//import java.awt.geom.*;
//import java.io.IOException;
import java.text.DecimalFormat;
import java.util.*;
import java.util.List;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;


/**
 * Velora Mart POS - Java Swing version (styled to match the Figma design).
 * Run: javac VeloraMart.java && java VeloraMart (JDK 17+, MySQL Connector/J on classpath)
 */
public class main extends JFrame {
    // ---- palette taken from the Figma frames ----
    static final Color BG = new Color(0xF4, 0xF7, 0xF0), SURF = Color.WHITE, G = new Color(0x1F, 0x5C, 0x3F),
            SOFT = new Color(0xE4, 0xEF, 0xE1), SAND = new Color(0xD8, 0xE8, 0xB4),
            LINE = new Color(0xE2, 0xE7, 0xDC), LINE2 = new Color(0xD3, 0xDA, 0xCD),
            MUT = new Color(0x6F, 0x7A, 0x6E), INK = new Color(0x14, 0x24, 0x1A), RED = new Color(0xB3, 0x26, 0x1E),
            CREAM = new Color(0xEE, 0xEC, 0xD8), HINT = new Color(0xA0, 0xA8, 0x9E), WARN = new Color(0xF6, 0xDF, 0xBE);
    static String[] CATS = { "Beverages", "Fruits", "Vegetables", "Pantry", "Others" };
    static final String PESO = "\u20B1";

    static class P {
        int id;
        String name, cat, unit;
        double price;
        int stock, reorder = 10;

        P(int id, String n, String c, String u, double p, int s) {
            this.id = id;
            name = n;
            cat = c;
            unit = u;
            price = p;
            stock = s;
        }
    }

    static class T {
        String id, time, method, cashier = "";
        List<String> items = new ArrayList<>();
        double total, paid, disc;
        int saleId, qty;
    }

    final List<P> products = new ArrayList<>();
    final List<T> txns = new ArrayList<>();
    final Map<P, Integer> cart = new LinkedHashMap<>();
    String disc = "1", method = "Cash", cat = "All items", query = "", view = "browse", txFilter = "All methods";
    double tender = 100;
    boolean admin;
    T last;
    int nextId = 100;

    final CardLayout root = new CardLayout();
    final JPanel rootP = new JPanel(root), content = new JPanel(new BorderLayout()), navBox = box();
    final JLabel who = lbl("Jamie Santos", 12, true, INK), role = lbl("Cashier", 11, false, MUT);
    JPanel gridP, cartCard;

    // =====================================================================
    // Custom-painted widgets (rounded cards, buttons, fields, logo)
    // =====================================================================
    static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    static Color blend(Color a, Color b, float t) {
        return new Color((int) (a.getRed() * (1 - t) + b.getRed() * t), (int) (a.getGreen() * (1 - t) + b.getGreen() * t),
                (int) (a.getBlue() * (1 - t) + b.getBlue() * t));
    }

    /** Rounded panel with optional outline - used for every card in the design. */
    static class Rnd extends JPanel {
        Color fill, stroke;
        int arc;
        float sw = 1f;

        Rnd(Color f, Color s, int a) {
            fill = f;
            stroke = s;
            arc = a;
            setOpaque(false);
        }

        public void setBackground(Color c) {
            fill = c;
            super.setBackground(c);
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            if (stroke != null) {
                g.setColor(stroke);
                g.setStroke(new BasicStroke(sw));
                int o = (int) (sw / 2);
                g.drawRoundRect(o, o, getWidth() - 1 - 2 * o, getHeight() - 1 - 2 * o, arc, arc);
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Rounded button (primary = dark green, soft = pale green, ghost = outlined). */
    static class RB extends JButton {
        Color bg, line;
        int arc = 10;

        RB(String t, Color bg, Color fg, Color line) {
            super(t);
            this.bg = bg;
            this.line = line;
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(fg);
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setColor(isEnabled() ? bg : new Color(0xD9, 0xDF, 0xD5));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            if (line != null && isEnabled()) {
                g.setColor(line);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    static class RBorder extends AbstractBorder {
        final Color c;
        final int arc, pv, ph;

        RBorder(Color c, int arc, int pv, int ph) {
            this.c = c;
            this.arc = arc;
            this.pv = pv;
            this.ph = ph;
        }

        public void paintBorder(Component cp, Graphics g0, int x, int y, int w, int h) {
            Graphics2D g = (Graphics2D) g0.create();
            aa(g);
            g.setColor(c);
            g.drawRoundRect(x, y, w - 1, h - 1, arc, arc);
            g.dispose();
        }

        public Insets getBorderInsets(Component cp) {
            return new Insets(pv, ph, pv, ph);
        }
    }

    static void paintHint(Graphics g0, JTextComponent t, String hint) {
        if (!t.getText().isEmpty() || hint.isEmpty())
            return;
        Graphics2D g = (Graphics2D) g0.create();
        aa(g);
        g.setColor(HINT);
        g.setFont(t.getFont());
        Insets i = t.getInsets();
        FontMetrics fm = g.getFontMetrics();
        g.drawString(hint, i.left, (t.getHeight() + fm.getAscent() - fm.getDescent()) / 2);
        g.dispose();
    }

    static class TF extends JTextField {
        String hint;

        TF(String s, String h) {
            super(s);
            hint = h;
            setPreferredSize(new Dimension(300, 38));
            setFont(new Font("SansSerif", Font.PLAIN, 12));
            setBorder(new RBorder(LINE2, 10, 6, 11));
            setBackground(Color.WHITE);
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            paintHint(g, this, hint);
        }
    }

    static class PF extends JPasswordField {
        String hint;

        PF(String h) {
            hint = h;
            setPreferredSize(new Dimension(300, 38));
            setBorder(new RBorder(LINE2, 10, 6, 11));
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            paintHint(g, this, hint);
        }
    }

 /** Velora logo mark: loads the image using ImageIcon without BufferedImage. */
static class Logo extends JComponent {
    final int sz;
    private Image iconImg;

    Logo(int sz) {
        this.sz = sz;
        setPreferredSize(new Dimension((int) (sz * 1.25), sz));
        setOpaque(false);

        // Load directly using ImageIcon (replace path with your image file)
        ImageIcon icon = new ImageIcon(getClass().getResource("/Red Professional Car Rent Poster.pdf (1).png"));
        // Or if loading from a folder: new ImageIcon("path/to/velora_logo.png");
        this.iconImg = icon.getImage();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        if (iconImg == null) return;

        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int imgW = iconImg.getWidth(this);
        int imgH = iconImg.getHeight(this);
        if (imgW <= 0 || imgH <= 0) return;

        // Calculate proportional size so the image doesn't stretch
        double scale = Math.min((double) getWidth() / imgW, (double) getHeight() / imgH);
        int drawW = (int) (imgW * scale);
        int drawH = (int) (imgH * scale);
        int x = (getWidth() - drawW) / 2;
        int y = (getHeight() - drawH) / 2;

        g.drawImage(iconImg, x, y, drawW, drawH, this);
        g.dispose();
    }
}
    // =====================================================================
    // helpers
    // =====================================================================
    static String peso(double n) {
        return PESO + new DecimalFormat("#,##0.##").format(n);
    }

    static JLabel lbl(String t, int sz, boolean b, Color c) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("SansSerif", b ? Font.BOLD : Font.PLAIN, sz));
        l.setForeground(c);
        return l;
    }

    static JPanel box() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    static <C extends JComponent> C L(C c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    static Component gap(int h) {
        return Box.createVerticalStrut(h);
    }

    static Rnd card() {
        Rnd p = new Rnd(SURF, LINE, 14);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        return p;
    }

    static JButton btnC(String t, Color bg, Color fg, Color line, Runnable r) {
        RB b = new RB(t, bg, fg, line);
        b.addActionListener(e -> r.run());
        return b;
    }

    static JButton btn(String t, boolean primary, Runnable r) {
        return primary ? btnC(t, G, Color.WHITE, null, r) : btnC(t, SOFT, G, null, r);
    }

    /** outlined pill used for category / payment / filter tabs */
    static JButton tab(String t, boolean on, Runnable r) {
        return on ? btnC(t, G, Color.WHITE, null, r) : btnC(t, SURF, INK, LINE2, r);
    }

    /** small square button (+ / - / clear) */
    static JButton sm(String t, Runnable r) {
        JButton b = btnC(t, SOFT, G, null, r);
        b.setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
        return b;
    }

    static JButton link(String t, Runnable r) {
        JButton b = new JButton(t);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setForeground(G);
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> r.run());
        return b;
    }

    static JPanel chip(String cat) {
        Color bg, fg;
        switch (cat) {
            case "Beverages" -> { bg = new Color(0xE0, 0xEA, 0xFB); fg = new Color(0x2F, 0x5F, 0xB3); }
            case "Fruits" -> { bg = new Color(0xE6, 0xF2, 0xD3); fg = new Color(0x3C, 0x7A, 0x1F); }
            case "Vegetables" -> { bg = new Color(0xD9, 0xEF, 0xE0); fg = new Color(0x1B, 0x6B, 0x3A); }
            case "Pantry" -> { bg = new Color(0xFB, 0xE6, 0xCC); fg = new Color(0xB0, 0x62, 0x14); }
            default -> { bg = new Color(0xEA, 0xE2, 0xF5); fg = new Color(0x6A, 0x4B, 0xA3); }
        }
        Rnd c = new Rnd(bg, null, 8);
        c.setLayout(new BorderLayout());
        c.setBorder(BorderFactory.createEmptyBorder(2, 7, 2, 7));
        c.add(lbl(cat.toUpperCase(), 9, true, fg));
        JPanel w = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        w.setOpaque(false);
        w.add(c);
        return w;
    }

    static TF tf(String s) {
        return new TF(s, "");
    }

    static TF tf(String s, String hint) {
        return new TF(s, hint);
    }

    static JPanel row(JComponent l, JComponent r) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(l, BorderLayout.WEST);
        p.add(r, BorderLayout.EAST);
        return p;
    }

    static void onChange(JTextField f, Runnable r) {
        f.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                r.run();
            }

            public void removeUpdate(DocumentEvent e) {
                r.run();
            }

            public void changedUpdate(DocumentEvent e) {
                r.run();
            }
        });
    }

    static double num(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    String greet() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return (h < 12 ? "Good morning" : h < 18 ? "Good afternoon" : "Good evening") + ", "
                + who.getText().split(" ")[0];
    }

    double sub() {
        double s = 0;
        for (var e : cart.entrySet())
            s += e.getKey().price * e.getValue();
        return s;
    }

    double dsc() {
        D d = dById(disc);
        double s = sub();
        if (d == null || d.value == 0 || s < d.min)
            return 0;
        double v = d.type.equals("Percentage") ? s * d.value / 100 : d.value;
        return Math.min(s, Math.round(v * 100) / 100.0);
    }

    double total() {
        return Math.round((sub() - dsc()) * 100) / 100.0;
    }

    int count() {
        int c = 0;
        for (int q : cart.values())
            c += q;
        return c;
    }

    // =====================================================================
    // database
    // =====================================================================
    static String env(String k, String d) {
        String v = System.getenv(k);
        return v == null ? d : v;
    }

    // Change DB_PASS to your MySQL password, or set the DB_PASS environment variable.
    static final String DB_URL = env("DB_URL",
            "jdbc:mysql://localhost:3306/velora_mart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Manila"),
            DB_USER = env("DB_USER", "root"), DB_PASS = env("DB_PASS", "Miano@2025302296");
    Connection db;
    int cashierId;
    String cashierName = "", roleName = "";

    static class D {
        int id;
        String name, type, period;
        double value, min;
    }

    final List<D> discounts = new ArrayList<>();

    static java.math.BigDecimal m(double v) {
        return java.math.BigDecimal.valueOf(v).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    void msg(String s) {
        JOptionPane.showMessageDialog(this, s);
    }

    void err(Exception e) {
        JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    static String sha256(String s) {
        try {
            StringBuilder b = new StringBuilder();
            for (byte x : MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8")))
                b.append(String.format("%02x", x));
            return b.toString();
        } catch (Exception e) {
            return "";
        }
    }

    static boolean passOk(String stored, String typed) {
        return stored.equals(typed) || stored.equalsIgnoreCase(sha256(typed));
    }

    D dById(String id) {
        for (D d : discounts)
            if (("" + d.id).equals(id))
                return d;
        return discounts.isEmpty() ? null : discounts.get(0);
    }

    String promoId() {
        for (D d : discounts)
            if (d.value > 0 && !d.name.toLowerCase().contains("senior") && sub() >= d.min)
                return "" + d.id;
        return "1";
    }

    int one(String sql, String arg) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement(sql)) {
            ps.setString(1, arg);
            ResultSet r = ps.executeQuery();
            return r.next() ? r.getInt(1) : -1;
        }
    }

    void loadAll() throws SQLException {
        products.clear();
        discounts.clear();
        List<String> cn = new ArrayList<>();
        try (Statement st = db.createStatement()) {
            ResultSet r = st
                    .executeQuery("SELECT Category_Name FROM Category WHERE Status='Active' ORDER BY Category_ID");
            while (r.next())
                cn.add(r.getString(1));
            CATS = cn.toArray(new String[0]);
            r = st.executeQuery(
                    "SELECT p.Product_ID,c.Category_Name,p.Product_Name,IFNULL(p.Unit,''),p.Price,p.Stock_Quantity,IFNULL(i.Reorder_Stock,10) FROM Product p JOIN Category c ON c.Category_ID=p.Category_ID LEFT JOIN Inventory i ON i.Product_ID=p.Product_ID WHERE p.Status='Active' ORDER BY p.Product_ID");
            while (r.next()) {
                P p = new P(r.getInt(1), r.getString(3), r.getString(2), r.getString(4), r.getDouble(5), r.getInt(6));
                p.reorder = r.getInt(7);
                products.add(p);
            }
            r = st.executeQuery(
                    "SELECT Discount_ID,Discount_Name,Discount_Type,Discount_Value,Min_Amount,Start_Date,End_Date FROM Discount WHERE Status='Active' AND CURDATE() BETWEEN Start_Date AND End_Date ORDER BY Discount_ID");
            while (r.next()) {
                D d = new D();
                d.id = r.getInt(1);
                d.name = r.getString(2);
                d.type = r.getString(3);
                d.value = r.getDouble(4);
                d.min = r.getDouble(5);
                d.period = r.getString(6) + " to " + r.getString(7);
                discounts.add(d);
            }
        }
    }

    void saveProduct(P ex, String name, String unit, String cat, double price, int stock) throws SQLException {
        int cid = one("SELECT Category_ID FROM Category WHERE Category_Name=?", cat);
        if (ex == null) {
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO Product (Category_ID,Product_Name,Price,Unit,Stock_Quantity,Status) VALUES (?,?,?,?,?,'Active')",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, cid);
                ps.setString(2, name);
                ps.setBigDecimal(3, m(price));
                ps.setString(4, unit);
                ps.setInt(5, stock);
                ps.executeUpdate();
                ResultSet k = ps.getGeneratedKeys();
                if (k.next())
                    try (PreparedStatement pi = db.prepareStatement(
                            "INSERT INTO Inventory (Product_ID,Current_Stock,Reorder_Stock,Date_Uploaded) VALUES (?,?,10,CURDATE())")) {
                        pi.setInt(1, k.getInt(1));
                        pi.setInt(2, stock);
                        pi.executeUpdate();
                    }
            }
        } else {
            try (PreparedStatement ps = db.prepareStatement(
                    "UPDATE Product SET Category_ID=?,Product_Name=?,Price=?,Unit=?,Stock_Quantity=? WHERE Product_ID=?")) {
                ps.setInt(1, cid);
                ps.setString(2, name);
                ps.setBigDecimal(3, m(price));
                ps.setString(4, unit);
                ps.setInt(5, stock);
                ps.setInt(6, ex.id);
                ps.executeUpdate();
            }
            // Keep Inventory synchronized even if the product did not yet have an Inventory row.
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO Inventory (Product_ID,Current_Stock,Reorder_Stock,Date_Uploaded) VALUES (?,?,10,CURDATE()) "
                            + "ON DUPLICATE KEY UPDATE Current_Stock=VALUES(Current_Stock)")) {
                ps.setInt(1, ex.id);
                ps.setInt(2, stock);
                ps.executeUpdate();
            }
        }
    }

    List<String> saleLines(int saleId) {
        List<String> out = new ArrayList<>();
        try (PreparedStatement ps = db.prepareStatement(
                "SELECT d.Quantity,p.Product_Name,d.Subtotal FROM Sales_Details d JOIN Product p ON p.Product_ID=d.Product_ID WHERE d.Sale_ID=?")) {
            ps.setInt(1, saleId);
            ResultSet r = ps.executeQuery();
            while (r.next())
                out.add(r.getInt(1) + " x " + r.getString(2) + "  " + peso(r.getDouble(3)));
        } catch (SQLException e) {
            err(e);
        }
        return out;
    }

    void login(String user, String pass, boolean wantAdmin) {
        try (PreparedStatement ps = db.prepareStatement(
                "SELECT Cashier_ID,Password,Full_Name,Role,Status FROM Cashier_Login WHERE Username=?")) {
            ps.setString(1, user.trim());
            ResultSet r = ps.executeQuery();
            if (!r.next() || !r.getString(5).equals("Active") || !passOk(r.getString(2), pass)) {
                msg("Invalid username or password.");
                return;
            }
            if (wantAdmin && r.getString(4).equals("Cashier")) {
                msg("This account does not have administrator access.");
                return;
            }
            cashierId = r.getInt(1);
            cashierName = r.getString(3);
            roleName = r.getString(4);
            signIn(wantAdmin);
        } catch (SQLException e) {
            err(e);
        }
    }

    void switchRole() {
        if (roleName.equals("Cashier")) {
            msg("Administrator access is required.");
            return;
        }
        signIn(!admin);
    }

    // =====================================================================
    // startup
    // =====================================================================
    // ---- connection helpers: open DB, explain failures, auto-import the SQL file if the DB is missing ----
    void openDb() throws SQLException {
        db = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        loadAll();
    }

    void connectDb() {
        Exception err;
        try {
            openDb();
            return;
        } catch (Exception e) {
            err = e;
        }
        if (err instanceof SQLException && ((SQLException) err).getErrorCode() == 1049
                && JOptionPane.showConfirmDialog(null,
                        "The database 'velora_mart' does not exist yet.\nCreate it now from the SQL file (full_1.sql)?",
                        "Database", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            try {
                importSql();
                openDb();
                return;
            } catch (Exception e) {
                err = e;
            }
        }
        JOptionPane.showMessageDialog(null,
                "Could not connect to MySQL.\n\n" + hint(err) + "\n\nDetails: " + err.getMessage(), "Database",
                JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }

    static String hint(Exception e) {
        String m = String.valueOf(e.getMessage());
        int code = e instanceof SQLException ? ((SQLException) e).getErrorCode() : 0;
        if (m.contains("No suitable driver"))
            return "The MySQL Connector/J .jar was not found. Keep mysql-connector-j-x.x.x.jar in this folder and start the app with run.bat.";
        if (code == 1045)
            return "MySQL rejected the username or password. Set DB_PASS (or edit DB_PASS in VeloraMart.java).";
        if (m.contains("Communications link failure") || m.contains("Connection refused"))
            return "MySQL is not running on localhost:3306. Start the MySQL service, then try again.";
        if (code == 1049)
            return "The velora_mart database does not exist. Put full_1.sql next to the app and choose Yes to import it.";
        return "Check that MySQL is running, the database is imported, and the connector .jar is on the classpath.";
    }

    /** Runs full_1.sql (or full.sql) from the current folder through JDBC - no mysql.exe needed. */
    void importSql() throws Exception {
        java.io.File f = new java.io.File("full_1.sql");
        if (!f.exists())
            f = new java.io.File("full.sql");
        if (!f.exists())
            throw new java.io.FileNotFoundException(
                    "full_1.sql was not found in " + new java.io.File(".").getAbsolutePath());
        StringBuilder sql = new StringBuilder();
        for (String line : java.nio.file.Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8))
            if (!line.trim().startsWith("--"))
                sql.append(line).append('\n');
        String url = DB_URL.replaceFirst("/velora_mart", "/");
        try (Connection c = DriverManager.getConnection(url, DB_USER, DB_PASS); Statement st = c.createStatement()) {
            for (String part : sql.toString().split(";")) {
                String q = part.trim();
                String u = q.toUpperCase();
                if (q.isEmpty() || u.startsWith("SELECT") || u.startsWith("SHOW") || u.startsWith("DESCRIBE"))
                    continue;
                st.execute(q);
            }
        }
    }

    public static void main(String[] a) throws Exception {
        UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        UIManager.put("OptionPane.background", SURF);
        UIManager.put("Panel.background", SURF);
        SwingUtilities.invokeLater(() -> new main().setVisible(true));
    }

    main() {
        super("Velora Mart - Point of Sale");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1240, 780);
        setLocationRelativeTo(null);
        connectDb();
        rootP.add(loginView(), "login");
        rootP.add(appShell(), "app");
        setContentPane(rootP);
        root.show(rootP, "login");
    }

    // =====================================================================
    // login (3 frames: Welcome Back / Forgot Password / Change Your Password)
    // =====================================================================
    JComponent loginView() {
        JPanel p = new JPanel(new GridLayout(1, 2));
        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(CREAM);
        left.setBorder(BorderFactory.createEmptyBorder(28, 44, 28, 44));

        JPanel hd = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        hd.setOpaque(false);
        hd.add(new Logo(40));
        JPanel tl = box();
        tl.add(lbl("VELORA MART", 13, true, G));
        tl.add(lbl("Fresh and easy every shift", 9, false, MUT));
        hd.add(tl);
        left.add(hd, BorderLayout.NORTH);

        JPanel mid = box();
        mid.add(Box.createVerticalGlue());
        mid.add(L(lbl("Good food.", 40, true, G)));
        mid.add(L(lbl("Great people.", 40, true, G)));
        mid.add(gap(6));
        mid.add(L(lbl("<html>A fresh start to every shift. Let\u2019s make every<br>checkout a little brighter.</html>",
                13, false, MUT)));
        mid.add(gap(34));
        mid.add(L(new Logo(120)));
        mid.add(L(lbl("VELORA", 34, true, G)));
        mid.add(L(lbl("\u2014  S Y S T E M  \u2014", 11, false, G)));
        mid.add(Box.createVerticalGlue());
        left.add(mid, BorderLayout.CENTER);
        left.add(lbl("YOUR NEIGHBORHOOD. YOUR MART.", 10, false, MUT), BorderLayout.SOUTH);

        CardLayout cl = new CardLayout();
        JPanel right = new JPanel(cl);
        right.setBackground(Color.WHITE);
        right.add(wrap(loginForm(cl, right)), "login");
        right.add(wrap(forgotForm(cl, right)), "forgot");
        right.add(wrap(changeForm(cl, right)), "change");
        p.add(left);
        p.add(right);
        return p;
    }

    JPanel wrap(JPanel f) {
        JPanel w = new JPanel(new GridBagLayout());
        w.setBackground(Color.WHITE);
        f.setPreferredSize(new Dimension(340, f.getPreferredSize().height));
        w.add(f);
        return w;
    }

    JPanel form(String title, String sub) {
        JPanel f = box();
        f.add(L(lbl(title, 22, true, INK)));
        f.add(gap(2));
        f.add(L(lbl("<html>" + sub + "</html>", 11, false, MUT)));
        f.add(gap(16));
        return f;
    }

    JPanel loginForm(CardLayout cl, JPanel right) {
        JPanel f = form("Welcome Back", "Enter your credentials to start your shift.");
        TF user = tf("", "Enter your username");
        PF pw = new PF("Enter your password");
        f.add(L(lbl("Username", 11, true, INK)));
        f.add(gap(4));
        f.add(L(user));
        f.add(gap(10));
        f.add(L(lbl("Password", 11, true, INK)));
        f.add(gap(4));
        f.add(L(pw));
        f.add(gap(8));
        JCheckBox rem = new JCheckBox("Remember me");
        rem.setOpaque(false);
        rem.setFont(new Font("SansSerif", Font.PLAIN, 11));
        f.add(L(row(rem, link("Forgot Password?", () -> cl.show(right, "forgot")))));
        f.add(gap(12));
        f.add(L(btn("Sign in as cashier \u2192", true,
                () -> login(user.getText(), new String(pw.getPassword()), false))));
        f.add(gap(8));
        f.add(L(btn("Sign in as administrator \u2192", false,
                () -> login(user.getText(), new String(pw.getPassword()), true))));
        f.add(gap(14));
        f.add(L(lbl(
                "<html><b>Cashier</b><br>Browse products, build carts and ring up sales.<br><br><b>Administrator</b><br>Manage inventory, discounts and sales activity.</html>",
                10, false, MUT)));
        return f;
    }

    JPanel forgotForm(CardLayout cl, JPanel right) {
        JPanel f = form("Forgot Password", "A code will be sent to your work email to help reset your password.");
        f.add(L(lbl("Email", 11, true, INK)));
        f.add(gap(4));
        f.add(L(tf("", "Enter your work email")));
        f.add(gap(14));
        f.add(L(btn("Submit \u2192", true, () -> cl.show(right, "change"))));
        f.add(gap(6));
        JButton back = link("\u2190 Back to Login", () -> cl.show(right, "login"));
        back.setAlignmentX(Component.LEFT_ALIGNMENT);
        f.add(back);
        return f;
    }

    JPanel changeForm(CardLayout cl, JPanel right) {
        JPanel f = form("Change Your Password", "Enter a new password below to change your password.");
        PF a = new PF("Enter your new password"), b = new PF("Confirm your new password");
        f.add(L(lbl("New password", 11, true, INK)));
        f.add(gap(4));
        f.add(L(a));
        f.add(gap(10));
        f.add(L(lbl("Re-enter new password", 11, true, INK)));
        f.add(gap(4));
        f.add(L(b));
        f.add(gap(8));
        JCheckBox show = new JCheckBox("Show password");
        show.setOpaque(false);
        show.setFont(new Font("SansSerif", Font.PLAIN, 11));
        show.addActionListener(e -> {
            char c = show.isSelected() ? (char) 0 : '\u2022';
            a.setEchoChar(c);
            b.setEchoChar(c);
        });
        f.add(L(show));
        f.add(L(lbl("\u2713 At least 15 characters", 10, false, G)));
        f.add(gap(14));
        f.add(L(btn("Enter \u2192", true, () -> cl.show(right, "login"))));
        return f;
    }

    void signIn(boolean adm) {
        admin = adm;
        cart.clear();
        disc = "1";
        who.setText(cashierName);
        role.setText(roleName);
        try {
            loadAll();
        } catch (SQLException e) {
            err(e);
        }
        root.show(rootP, "app");
        showView(adm ? "overview" : "browse");
    }

    // =====================================================================
    // shell: sidebar + content
    // =====================================================================
    JComponent appShell() {
        JPanel s = new JPanel(new BorderLayout());
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(SURF);
        side.setPreferredSize(new Dimension(200, 10));
        side.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, LINE),
                BorderFactory.createEmptyBorder(18, 14, 16, 14)));

        JPanel top = box();
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        brand.setOpaque(false);
        brand.add(new Logo(30));
        JPanel bt = box();
        bt.add(lbl("VELORA MART", 12, true, G));
        bt.add(lbl("POINT OF SALE", 8, false, MUT));
        brand.add(bt);
        top.add(L(brand));
        top.add(gap(18));
        top.add(navBox);

        JPanel bot = box();
        Rnd br = card();
        br.setBackground(SOFT);
        br.stroke = null;
        br.add(L(lbl("Poblacion branch", 11, true, INK)));
        br.add(L(lbl("Register 01 \u2022 Online", 10, false, MUT)));
        br.add(L(lbl("Shift opened 8:00 AM", 10, false, MUT)));
        bot.add(L(br));
        bot.add(gap(14));
        bot.add(L(who));
        bot.add(L(role));
        bot.add(gap(8));
        bot.add(L(btnC("Switch role", SURF, INK, LINE2, this::switchRole)));
        bot.add(gap(6));
        bot.add(L(btnC("Sign out", SURF, INK, LINE2, () -> root.show(rootP, "login"))));
        side.add(top, BorderLayout.NORTH);
        side.add(bot, BorderLayout.SOUTH);
        content.setBackground(BG);
        s.add(side, BorderLayout.WEST);
        s.add(content, BorderLayout.CENTER);
        return s;
    }

    void buildNav() {
        navBox.removeAll();
        String[][] it = admin
                ? new String[][] { { "overview", "Overview" }, { "products", "Products" },
                        { "transactions", "Transactions" }, { "discounts", "Discounts" } }
                : new String[][] { { "browse", "Sale" } };
        String on = view.equals("add") ? "products"
                : List.of("checkout", "pay", "receipt").contains(view) ? "browse" : view;
        for (String[] i : it) {
            boolean act = on.equals(i[0]);
            JButton b = btnC(i[1], act ? G : SURF, act ? Color.WHITE : INK, null, () -> showView(i[0]));
            b.setHorizontalAlignment(SwingConstants.LEFT);
            navBox.add(L(b));
            navBox.add(gap(4));
        }
    }

    void showView(String v) {
        view = v;
        buildNav();
        JComponent c = switch (v) {
            case "checkout" -> checkout();
            case "pay" -> pay();
            case "receipt" -> receipt();
            case "overview" -> overview();
            case "products" -> products();
            case "transactions" -> transactions();
            case "discounts" -> discounts();
            default -> browse();
        };
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(null);
        sp.getViewport().setBackground(BG);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        content.removeAll();
        content.add(sp);
        content.revalidate();
        content.repaint();
        navBox.revalidate();
        navBox.repaint();
    }

    JPanel page(String title, JComponent body) {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setBackground(BG);
        p.setBorder(BorderFactory.createEmptyBorder(18, 26, 18, 26));
        JPanel l = box();
        l.add(L(lbl("Workspace / Register 01", 10, false, MUT)));
        l.add(L(lbl(title, 18, true, INK)));
        String date = new java.text.SimpleDateFormat("EEEE, d MMM yyyy").format(new java.util.Date());
        JPanel h = row(l, lbl("<html><div style='text-align:right'>" + date + "<br>Poblacion, Philippines</div></html>",
                10, false, MUT));
        p.add(h, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    Rnd banner(Color bg, String html, JComponent right) {
        Rnd ban = new Rnd(bg, null, 12);
        ban.setLayout(new BorderLayout());
        ban.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        ban.add(lbl(html, 11, false, INK), BorderLayout.WEST);
        if (right != null)
            ban.add(right, BorderLayout.EAST);
        return ban;
    }

    // =====================================================================
    // cashier: browse
    // =====================================================================
    JComponent browse() {
        JPanel left = box();
        left.add(L(lbl("Product catalog", 22, true, INK)));
        left.add(L(lbl("Everyday essentials, all in one place.", 11, false, MUT)));
        left.add(gap(10));
        TF q = tf(query, "Search products or scan a barcode...");
        onChange(q, () -> {
            query = q.getText();
            refreshGrid();
        });
        left.add(L(q));
        left.add(gap(10));
        left.add(L(banner(SAND,
                "<html><b>A little holiday cheer. A little more savings.</b><br>10% off eligible purchases through 31 December</html>",
                btn("View offer", true, () -> {
                    disc = promoId();
                    showView("checkout");
                }))));
        left.add(gap(10));
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tabs.setOpaque(false);
        List<String> names = new ArrayList<>();
        names.add("All items");
        names.addAll(List.of(CATS));
        for (String n : names)
            tabs.add(tab(n, cat.equals(n), () -> {
                cat = n;
                showView("browse");
            }));
        left.add(L(tabs));
        left.add(gap(10));
        gridP = new JPanel(new GridLayout(0, 3, 12, 12));
        gridP.setOpaque(false);
        JPanel gw = new JPanel(new BorderLayout());
        gw.setOpaque(false);
        gw.add(gridP, BorderLayout.NORTH);
        left.add(L(gw));
        gw.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        cartCard = card();
        cartCard.setPreferredSize(new Dimension(310, 10));
        refreshGrid();
        refreshCart();
        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setOpaque(false);
        body.add(left, BorderLayout.CENTER);
        body.add(cartCard, BorderLayout.EAST);
        return page(greet(), body);
    }

    void refreshGrid() {
        gridP.removeAll();
        int n = 0;
        for (P p : products) {
            if (!(cat.equals("All items") || p.cat.equals(cat)) || !p.name.toLowerCase().contains(query.toLowerCase()))
                continue;
            n++;
            Rnd c = card();
            c.add(L(chip(p.cat)));
            c.add(gap(6));
            c.add(L(lbl(p.name, 13, true, INK)));
            c.add(L(lbl(p.unit + " \u00b7 " + p.stock + " in stock", 10, false, MUT)));
            c.add(gap(8));
            c.add(L(row(lbl(peso(p.price), 15, true, INK), sm("+", () -> {
                cart.merge(p, 1, Integer::sum);
                refreshCart();
            }))));
            gridP.add(c);
        }
        if (n == 0)
            gridP.add(lbl("No products match your search.", 12, false, MUT));
        gridP.revalidate();
        gridP.repaint();
    }

    void refreshCart() {
        cartCard.removeAll();
        cartCard.add(L(row(lbl("Current sale", 15, true, INK), sm("Clear", this::askClear))));
        cartCard.add(L(lbl("REG-00126", 10, false, MUT)));
        cartCard.add(gap(10));
        if (cart.isEmpty())
            cartCard.add(L(lbl("No items yet. Click + on a product.", 12, false, MUT)));
        for (var e : new ArrayList<>(cart.entrySet())) {
            P p = e.getKey();
            Rnd r = new Rnd(SURF, LINE, 10);
            r.setLayout(new BorderLayout());
            r.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            JPanel q = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            q.setOpaque(false);
            q.add(sm("\u2212", () -> chg(p, -1)));
            q.add(lbl("" + e.getValue(), 12, true, INK));
            q.add(sm("+", () -> chg(p, 1)));
            JPanel nm = box();
            nm.add(L(lbl(p.name, 12, true, INK)));
            nm.add(gap(4));
            nm.add(L(q));
            r.add(nm, BorderLayout.WEST);
            r.add(lbl(peso(p.price * e.getValue()), 12, true, INK), BorderLayout.EAST);
            cartCard.add(L(r));
            cartCard.add(gap(6));
        }
        cartCard.add(Box.createVerticalGlue());
        totals(cartCard);
        JButton go = btn("Continue to checkout \u2192", true, () -> showView("checkout"));
        go.setEnabled(!cart.isEmpty());
        cartCard.add(gap(10));
        cartCard.add(L(go));
        cartCard.add(gap(4));
        cartCard.add(L(lbl("Cash \u2022 GCash \u2022 Maya", 10, false, MUT)));
        cartCard.revalidate();
        cartCard.repaint();
    }

    void totals(JPanel c) {
        c.add(gap(8));
        c.add(L(row(lbl("Items", 11, false, MUT), lbl("" + count(), 11, false, MUT))));
        c.add(gap(2));
        c.add(L(row(lbl("Subtotal", 11, false, MUT), lbl(peso(sub()), 11, false, INK))));
        c.add(gap(2));
        c.add(L(row(lbl(dsc() == 0 ? "No discount" : "Discount", 11, false, MUT), lbl(peso(dsc()), 11, false, INK))));
        c.add(gap(8));
        Rnd t = new Rnd(SOFT, null, 10);
        t.setLayout(new BorderLayout());
        t.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        t.add(lbl("Total", 12, true, G), BorderLayout.WEST);
        t.add(lbl(peso(total()), 20, true, G), BorderLayout.EAST);
        c.add(L(t));
    }

    void chg(P p, int d) {
        int q = cart.getOrDefault(p, 0) + d;
        if (q <= 0)
            cart.remove(p);
        else
            cart.put(p, q);
        refreshCart();
    }

    void askClear() {
        if (cart.isEmpty())
            return;
        if (JOptionPane.showConfirmDialog(this,
                "This removes all products from the current sale.\nCompleted transactions will not be affected.",
                "Start over?", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            cart.clear();
            disc = "1";
            refreshCart();
        }
    }

    // =====================================================================
    // cashier: checkout, pay, receipt
    // =====================================================================
    JPanel summary() {
        Rnd c = card();
        c.setPreferredSize(new Dimension(310, 10));
        c.add(L(lbl("Order summary", 15, true, INK)));
        c.add(L(lbl("REG-00126 \u00b7 Register 01", 10, false, MUT)));
        c.add(gap(8));
        cart.forEach((p, q) -> {
            c.add(L(row(lbl(q + " \u00d7 " + p.name, 11, false, INK), lbl(peso(p.price * q), 11, false, INK))));
            c.add(gap(3));
        });
        totals(c);
        return c;
    }

    JComponent checkout() {
        JPanel left = box();
        left.add(L(link("\u2190 Back to cart", () -> showView("browse"))));
        left.add(gap(8));
        left.add(L(lbl("Make a good deal better.", 22, true, INK)));
        left.add(L(lbl("Choose the right savings for this customer.", 11, false, MUT)));
        left.add(gap(12));
        for (D x : discounts) {
            if (sub() < x.min)
                continue;
            boolean on = disc.equals("" + x.id);
            Rnd c = card();
            if (on) {
                c.stroke = G;
                c.sw = 2f;
            }
            String v = x.value == 0 ? "Keep regular prices."
                    : x.type.equals("Percentage")
                            ? new DecimalFormat("0.##").format(x.value) + "% off"
                                    + (x.min > 0 ? " \u00b7 min " + peso(x.min) : "")
                            : peso(x.value) + " off";
            JPanel t = box();
            t.add(L(lbl(x.name, 14, true, INK)));
            t.add(L(lbl(v, 11, false, MUT)));
            c.add(L(row(t, tab(on ? "Selected" : "Select", on, () -> {
                disc = "" + x.id;
                showView("checkout");
            }))));
            left.add(L(c));
            left.add(gap(10));
        }
        D cur = dById(disc);
        if (cur != null && cur.name.toLowerCase().contains("senior")) {
            Rnd c = card();
            c.add(L(lbl("Senior ID number", 11, true, INK)));
            c.add(gap(4));
            c.add(L(tf("", "Enter ID number")));
            c.add(gap(8));
            c.add(L(lbl("Customer name", 11, true, INK)));
            c.add(gap(4));
            c.add(L(tf("", "Enter customer name")));
            left.add(L(c));
        }
        JPanel s = summary();
        s.add(gap(10));
        JButton go = btn("Continue to payment \u2192", true, () -> {
            tender = Math.ceil(total() / 100) * 100;
            showView("pay");
        });
        go.setEnabled(!cart.isEmpty());
        s.add(L(go));
        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setOpaque(false);
        body.add(left, BorderLayout.CENTER);
        body.add(s, BorderLayout.EAST);
        return page(greet(), body);
    }

    JComponent pay() {
        JPanel left = box();
        left.add(L(link("\u2190 Back to discount", () -> showView("checkout"))));
        left.add(gap(8));
        left.add(L(lbl("A smooth finish.", 22, true, INK)));
        left.add(L(lbl("Choose a payment method and complete this sale.", 11, false, MUT)));
        left.add(gap(12));
        JPanel seg = new JPanel(new GridLayout(1, 3, 6, 0));
        seg.setOpaque(false);
        for (String m : new String[] { "Cash", "GCash", "Maya" })
            seg.add(tab(m, method.equals(m), () -> {
                method = m;
                showView("pay");
            }));
        left.add(L(seg));
        left.add(gap(12));
        Rnd c = card();
        c.add(L(lbl(method + " payment", 15, true, INK)));
        c.add(gap(10));
        if (method.equals("Cash")) {
            TF tn = tf(new DecimalFormat("0.##").format(tender));
            JLabel ch = lbl("", 22, true, G);
            JButton done = btn("Complete cash sale \u2192", true, this::finish);
            Runnable upd = () -> {
                tender = num(tn.getText());
                double d = tender - total();
                ch.setText(d < 0 ? "Short " + peso(-d) : peso(d));
                ch.setForeground(d < 0 ? RED : G);
                done.setEnabled(d >= 0 && !cart.isEmpty());
            };
            onChange(tn, upd);
            c.add(L(lbl("CASH RECEIVED", 9, true, MUT)));
            c.add(gap(4));
            c.add(L(tn));
            c.add(gap(8));
            JPanel q = new JPanel(new GridLayout(1, 4, 6, 0));
            q.setOpaque(false);
            for (int v : new int[] { 200, 500, 1000 })
                q.add(btnC(PESO + v, SURF, INK, LINE2, () -> tn.setText("" + v)));
            q.add(btnC("Exact amount", SURF, INK, LINE2, () -> tn.setText(new DecimalFormat("0.##").format(total()))));
            c.add(L(q));
            c.add(gap(10));
            c.add(L(lbl("CHANGE DUE", 9, true, MUT)));
            c.add(L(ch));
            c.add(gap(10));
            c.add(L(done));
            upd.run();
        } else {
            boolean gc = method.equals("GCash");
            Rnd qr = new Rnd(gc ? new Color(0xE3, 0xED, 0xFF) : new Color(0xDC, 0xF2, 0xE4), null, 12);
            qr.setLayout(new BorderLayout());
            qr.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
            Color fg = gc ? new Color(0x0A, 0x54, 0xD6) : new Color(0x0A, 0x8F, 0x4D);
            qr.add(lbl("<html><span style='font-size:8px'>" + method.toUpperCase()
                    + " / MERCHANT PAYMENT</span><br>Daily Mart \u00b7 Poblacion<br><span style='font-size:26px'><b>"
                    + peso(total()) + "</b></span></html>", 12, false, fg), BorderLayout.WEST);
            qr.add(lbl(gc ? "GCash" : "maya", 30, true, fg), BorderLayout.EAST);
            c.add(L(qr));
            c.add(gap(12));
            c.add(L(btn("Confirm demo " + method + " payment \u2192", true, this::walletFlow)));
        }
        left.add(L(c));
        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setOpaque(false);
        body.add(left, BorderLayout.CENTER);
        body.add(summary(), BorderLayout.EAST);
        return page(greet(), body);
    }

    void walletFlow() {
        JDialog d = new JDialog(this, method, true);
        boolean gc = method.equals("GCash");
        Color fg = gc ? new Color(0x0A, 0x54, 0xD6) : new Color(0x0A, 0x8F, 0x4D);
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(26, 60, 26, 60));
        JLabel logo = lbl(gc ? "GCash" : "maya", 30, true, fg);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel l = lbl("Waiting for payment\u2026", 14, true, INK);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(logo);
        p.add(gap(14));
        p.add(l);
        d.add(p);
        d.pack();
        d.setLocationRelativeTo(this);
        javax.swing.Timer t1 = new javax.swing.Timer(1400, e -> l.setText("\u2713 Payment received: " + peso(total())));
        t1.setRepeats(false);
        t1.start();
        javax.swing.Timer t2 = new javax.swing.Timer(2600, e -> {
            d.dispose();
            tender = total();
            finish();
        });
        t2.setRepeats(false);
        t2.start();
        d.setVisible(true);
    }

    void finish() {
        double sub = sub(), dd = dsc(), tot = total();
        int saleId;
        T t = new T();
        try {
            db.setAutoCommit(false);
            for (var e : cart.entrySet())
                if (e.getKey().stock < e.getValue())
                    throw new SQLException("Not enough stock for " + e.getKey().name);
            int pm = one("SELECT Payment_Method_ID FROM Payment_Method WHERE Method_Name=?", method);
            if (pm < 0)
                throw new SQLException("Unknown payment method " + method);
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO Sales_Transactions (Cashier_ID,Payment_Method_ID,Discount_ID,Subtotal,Discount_Amount,Total_Amount,Reference_No,Payment_Status) VALUES (?,?,?,?,?,?,?,'Paid')",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, cashierId);
                ps.setInt(2, pm);
                ps.setInt(3, dById(disc).id);
                ps.setBigDecimal(4, m(sub));
                ps.setBigDecimal(5, m(dd));
                ps.setBigDecimal(6, m(sub).subtract(m(dd)));
                ps.setString(7, "TMP-" + System.nanoTime());
                ps.executeUpdate();
                ResultSet k = ps.getGeneratedKeys();
                k.next();
                saleId = k.getInt(1);
            }
            try (PreparedStatement ps = db
                    .prepareStatement("UPDATE Sales_Transactions SET Reference_No=? WHERE Sale_ID=?")) {
                ps.setString(1, "REF-" + saleId);
                ps.setInt(2, saleId);
                ps.executeUpdate();
            }
            int items = 0;
            for (var e : cart.entrySet()) {
                P p = e.getKey();
                int q = e.getValue();
                items += q;
                try (PreparedStatement ps = db.prepareStatement(
                        "INSERT INTO Sales_Details (Sale_ID,Product_ID,Quantity,Unit_Price,Discount,Subtotal) VALUES (?,?,?,?,0,?)")) {
                    ps.setInt(1, saleId);
                    ps.setInt(2, p.id);
                    ps.setInt(3, q);
                    ps.setBigDecimal(4, m(p.price));
                    ps.setBigDecimal(5, m(p.price).multiply(java.math.BigDecimal.valueOf(q)));
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = db
                        .prepareStatement("UPDATE Product SET Stock_Quantity=Stock_Quantity-? WHERE Product_ID=?")) {
                    ps.setInt(1, q);
                    ps.setInt(2, p.id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = db.prepareStatement(
                        "UPDATE Inventory SET Current_Stock=GREATEST(Current_Stock-?,0) WHERE Product_ID=?")) {
                    ps.setInt(1, q);
                    ps.setInt(2, p.id);
                    ps.executeUpdate();
                }
                t.items.add(q + " x " + p.name + "  " + peso(p.price * q));
            }
            try (PreparedStatement ps = db.prepareStatement(
                    "INSERT INTO Receipt (Sale_ID,Receipt_Number,Total_Items,Total_Amount) VALUES (?,?,?,?)")) {
                ps.setInt(1, saleId);
                ps.setString(2, "RCPT-" + saleId);
                ps.setInt(3, items);
                ps.setBigDecimal(4, m(sub).subtract(m(dd)));
                ps.executeUpdate();
            }
            db.commit();
            t.id = "RCPT-" + saleId;
            t.saleId = saleId;
        } catch (SQLException e) {
            try {
                db.rollback();
            } catch (SQLException x) {
            }
            err(e);
            return;
        } finally {
            try {
                db.setAutoCommit(true);
            } catch (SQLException x) {
            }
        }
        t.time = new java.text.SimpleDateFormat("h:mm a").format(new java.util.Date());
        t.method = method;
        t.total = tot;
        t.paid = method.equals("Cash") ? tender : tot;
        t.disc = dd;
        t.cashier = cashierName;
        for (var e : cart.entrySet())
            e.getKey().stock = Math.max(0, e.getKey().stock - e.getValue());
        last = t;
        cart.clear();
        disc = "1";
        showView("receipt");
    }

    JComponent receipt() {
        T t = last;
        Rnd ban = banner(SAND,
                "<html><span style='font-size:8px'>SALE COMPLETE</span><br><span style='font-size:16px'><b>Another good day at Daily Mart.</b></span><br>Payment received. Your receipt is ready.</html>",
                null);
        Rnd r = card();
        r.add(L(lbl("daily MART", 16, true, G)));
        r.add(L(lbl("Poblacion branch \u00b7 Receipt " + t.id + " \u00b7 Cashier: " + cashierName, 10, false, MUT)));
        r.add(gap(10));
        for (String i : t.items) {
            r.add(L(lbl(i, 12, false, INK)));
            r.add(gap(3));
        }
        r.add(gap(10));
        r.add(L(row(lbl("Discount", 12, false, MUT), lbl(peso(t.disc), 12, false, MUT))));
        r.add(gap(4));
        r.add(L(row(lbl("TOTAL PAID", 13, true, INK), lbl(peso(t.total), 20, true, G))));
        r.add(L(row(lbl("Payment method", 12, false, MUT), lbl(t.method, 12, false, MUT))));
        r.add(gap(10));
        r.add(L(lbl("Thank you for shopping small. See you tomorrow!", 11, false, MUT)));
        Rnd s = card();
        s.setPreferredSize(new Dimension(290, 10));
        s.add(L(lbl("All set.", 16, true, INK)));
        s.add(gap(2));
        s.add(L(lbl("<html>A record of this sale is available in the admin transaction history.</html>", 11, false,
                MUT)));
        s.add(gap(12));
        s.add(L(btn("Start a new sale \u2192", true, () -> showView("browse"))));
        s.add(gap(14));
        s.add(L(lbl("CASH CHANGE", 9, true, MUT)));
        s.add(L(lbl(peso(Math.max(0, t.paid - t.total)), 22, true, G)));
        JPanel rw = new JPanel(new BorderLayout(16, 0));
        rw.setOpaque(false);
        rw.add(r, BorderLayout.CENTER);
        rw.add(s, BorderLayout.EAST);
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(ban, BorderLayout.NORTH);
        body.add(rw, BorderLayout.CENTER);
        return page(greet(), body);
    }

    // =====================================================================
    // admin
    // =====================================================================
    JComponent overview() {
        double rev = 0;
        int n = 0;
        int[] d = new int[7];
        List<String> cn = new ArrayList<>();
        List<Double> cv = new ArrayList<>();
        List<String[]> recent = new ArrayList<>();
        try (Statement st = db.createStatement()) {
            ResultSet r = st.executeQuery(
                    "SELECT IFNULL(SUM(Total_Amount),0),COUNT(*) FROM Sales_Transactions WHERE Payment_Status='Paid'");
            if (r.next()) {
                rev = r.getDouble(1);
                n = r.getInt(2);
            }
            double[] day = new double[7];
            double mx = 1;
            r = st.executeQuery(
                    "SELECT DAYOFWEEK(Sale_Date),SUM(Total_Amount) FROM Sales_Transactions WHERE Payment_Status='Paid' GROUP BY 1");
            while (r.next()) {
                day[(r.getInt(1) + 5) % 7] = r.getDouble(2);
                mx = Math.max(mx, r.getDouble(2));
            }
            for (int i = 0; i < 7; i++)
                d[i] = (int) Math.round(day[i] * 100 / mx);
            r = st.executeQuery(
                    "SELECT c.Category_Name,SUM(sd.Subtotal) FROM Sales_Details sd JOIN Product p ON p.Product_ID=sd.Product_ID JOIN Category c ON c.Category_ID=p.Category_ID GROUP BY c.Category_Name ORDER BY 2 DESC LIMIT 5");
            while (r.next()) {
                cn.add(r.getString(1));
                cv.add(r.getDouble(2));
            }
            r = st.executeQuery(
                    "SELECT IFNULL(rc.Receipt_Number,CONCAT('REF-',s.Sale_ID)),s.Sale_Date,pm.Method_Name,s.Total_Amount FROM Sales_Transactions s JOIN Payment_Method pm ON pm.Payment_Method_ID=s.Payment_Method_ID LEFT JOIN Receipt rc ON rc.Sale_ID=s.Sale_ID ORDER BY s.Sale_ID DESC LIMIT 4");
            while (r.next())
                recent.add(new String[] { r.getString(1),
                        new java.text.SimpleDateFormat("MMM d, h:mm a").format(r.getTimestamp(2)), r.getString(3),
                        peso(r.getDouble(4)) });
        } catch (SQLException e) {
            err(e);
        }
        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        String[][] st = { { "Total sales", peso(rev) }, { "Transactions", "" + n },
                { "Average sale", peso(n == 0 ? 0 : rev / n) }, { "Active products", "" + products.size() } };
        for (String[] s : st) {
            Rnd c = card();
            c.add(L(lbl(s[0], 10, false, MUT)));
            c.add(gap(2));
            c.add(L(lbl(s[1], 20, true, INK)));
            stats.add(c);
        }
        JPanel bars = new JPanel() {
            protected void paintComponent(Graphics g0) {
                super.paintComponent(g0);
                Graphics2D g = (Graphics2D) g0.create();
                aa(g);
                int w = getWidth() / d.length;
                String[] dn = { "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun" };
                g.setFont(new Font("SansSerif", Font.PLAIN, 10));
                for (int i = 0; i < d.length; i++) {
                    g.setColor(i == 5 ? G : new Color(0xB9, 0xD2, 0xC0));
                    int h = d[i] * (getHeight() - 28) / 100;
                    g.fillRoundRect(i * w + 10, getHeight() - 20 - h, w - 20, Math.max(h, 2), 6, 6);
                    g.setColor(MUT);
                    g.drawString(dn[i], i * w + 10 + (w - 20) / 2 - 9, getHeight() - 5);
                }
                g.dispose();
            }
        };
        bars.setOpaque(false);
        bars.setPreferredSize(new Dimension(10, 170));
        Rnd bc = card();
        bc.setLayout(new BorderLayout());
        bc.add(lbl("Sales activity", 13, true, INK), BorderLayout.NORTH);
        bc.add(bars);
        Rnd cats = card();
        cats.add(L(lbl("Sales by category", 13, true, INK)));
        double ct = 0;
        for (double v : cv)
            ct += v;
        for (int i = 0; i < cn.size(); i++) {
            int pc = (int) Math.round(cv.get(i) * 100 / ct);
            JProgressBar b = new JProgressBar(0, 100);
            b.setValue(pc);
            b.setForeground(G);
            b.setBackground(SOFT);
            b.setBorderPainted(false);
            b.setStringPainted(true);
            b.setString(cn.get(i) + " " + pc + "%");
            cats.add(gap(8));
            cats.add(L(b));
        }
        JPanel mid = new JPanel(new GridLayout(1, 2, 12, 0));
        mid.setOpaque(false);
        mid.add(bc);
        mid.add(cats);

        Rnd rt = card();
        rt.add(L(row(lbl("Recent transactions", 13, true, INK),
                link("View all", () -> showView("transactions")))));
        rt.add(gap(6));
        for (String[] x : recent) {
            JPanel rw = new JPanel(new GridLayout(1, 4));
            rw.setOpaque(false);
            rw.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, LINE));
            for (String c : x)
                rw.add(lbl(c, 11, false, INK));
            rt.add(L(rw));
            rt.add(gap(4));
        }
        if (recent.isEmpty())
            rt.add(L(lbl("No sales recorded yet.", 11, false, MUT)));

        long low = products.stream().filter(p -> p.stock <= p.reorder).count();
        Rnd ban = banner(WARN, "<html><b>Keep the shelves happy.</b><br>" + low
                + " products are at or below their reorder level.</html>",
                btn("Manage products", true, () -> showView("products")));
        JPanel head = row(lbl("Your store at a glance", 22, true, INK),
                btn("Open new sale \u2192", true, () -> signIn(false)));
        JPanel body = box();
        body.add(L(head));
        body.add(gap(12));
        body.add(L(stats));
        body.add(gap(12));
        body.add(L(mid));
        mid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 210));
        body.add(gap(12));
        body.add(L(rt));
        body.add(gap(12));
        body.add(L(ban));
        return page("Manage your store", body);
    }

    JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(30);
        t.setGridColor(LINE);
        t.setShowVerticalLines(false);
        t.setFont(new Font("SansSerif", Font.PLAIN, 12));
        t.setSelectionBackground(SOFT);
        t.setSelectionForeground(INK);
        t.getTableHeader().setBackground(SOFT);
        t.getTableHeader().setForeground(MUT);
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 11));
        return t;
    }

    JScrollPane tableScroll(JTable t, int h) {
        JScrollPane sp = new JScrollPane(t);
        sp.setBorder(BorderFactory.createLineBorder(LINE));
        sp.getViewport().setBackground(SURF);
        sp.setPreferredSize(new Dimension(700, h));
        return sp;
    }

    JComponent products() {
        DefaultTableModel m = new DefaultTableModel(
                new String[] { "Product", "Category", "Unit", "Price", "Stock", "Status" }, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        for (P p : products)
            m.addRow(new Object[] { p.name, p.cat, p.unit, peso(p.price), p.stock,
                    p.stock <= p.reorder ? "Low" : "Active" });
        JTable t = table(m);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        bar.add(btn("+ Add product", true, () -> productDialog(null)));
        bar.add(btn("Edit selected", false, () -> {
            int r = t.getSelectedRow();
            if (r >= 0)
                productDialog(products.get(r));
        }));
        bar.add(btnC("Delete selected", new Color(0xFB, 0xE3, 0xE0), RED, null, () -> {
            int r = t.getSelectedRow();
            if (r < 0)
                return;
            if (JOptionPane.showConfirmDialog(this,
                    "Remove " + products.get(r).name
                            + " from the catalog?\nIt is marked Inactive so past sales keep their records.",
                    "Delete product?", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
                return;
            try (PreparedStatement ps = db
                    .prepareStatement("UPDATE Product SET Status='Inactive' WHERE Product_ID=?")) {
                ps.setInt(1, products.get(r).id);
                ps.executeUpdate();
                cart.remove(products.get(r));
                loadAll();
                showView("products");
            } catch (SQLException ex) {
                err(ex);
            }
        }));
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        JPanel top = box();
        top.add(L(lbl("Products", 22, true, INK)));
        top.add(L(lbl("Keep your catalog fresh and accurate.", 11, false, MUT)));
        top.add(gap(10));
        top.add(L(bar));
        body.add(top, BorderLayout.NORTH);
        body.add(tableScroll(t, 460), BorderLayout.CENTER);
        return page("Manage your store", body);
    }

    void productDialog(P ex) {
        JDialog d = new JDialog(this, ex == null ? "Add a new product" : "Edit product", true);
        JPanel f = new JPanel(new GridLayout(0, 2, 10, 10));
        f.setBackground(SURF);
        f.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        TF nm = tf(ex == null ? "" : ex.name), un = tf(ex == null ? "" : ex.unit),
                pr = tf(ex == null ? "" : "" + ex.price), sk = tf(ex == null ? "" : "" + ex.stock);
        JComboBox<String> cb = new JComboBox<>(CATS);
        if (ex != null)
            cb.setSelectedItem(ex.cat);
        f.add(lbl("Product name", 12, true, INK));
        f.add(nm);
        f.add(lbl("Unit", 12, true, INK));
        f.add(un);
        f.add(lbl("Category", 12, true, INK));
        f.add(cb);
        f.add(lbl("Price (" + PESO + ")", 12, true, INK));
        f.add(pr);
        f.add(lbl("Stock", 12, true, INK));
        f.add(sk);
        f.add(btnC("Cancel", SURF, INK, LINE2, d::dispose));
        f.add(btn(ex == null ? "Save product" : "Save changes", true, () -> {
            if (nm.getText().isBlank() || num(pr.getText()) <= 0) {
                JOptionPane.showMessageDialog(d, "Add a name and a price to continue.");
                return;
            }
            try {
                saveProduct(ex, nm.getText().trim(), un.getText().isBlank() ? "each" : un.getText().trim(),
                        (String) cb.getSelectedItem(), num(pr.getText()), (int) num(sk.getText()));
                loadAll();
                d.dispose();
                showView("products");
            } catch (SQLException e) {
                err(e);
            }
        }));
        d.add(f);
        d.pack();
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    JComponent transactions() {
        DefaultTableModel m = new DefaultTableModel(
                new String[] { "Receipt", "Date", "Cashier", "Items", "Method", "Total" }, 0) {
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        List<T> shown = new ArrayList<>();
        try (Statement st = db.createStatement()) {
            ResultSet r = st.executeQuery(
                    "SELECT s.Sale_ID,IFNULL(rc.Receipt_Number,CONCAT('REF-',s.Sale_ID)),s.Sale_Date,c.Full_Name,pm.Method_Name,s.Total_Amount,s.Discount_Amount,IFNULL((SELECT SUM(Quantity) FROM Sales_Details d WHERE d.Sale_ID=s.Sale_ID),0) FROM Sales_Transactions s JOIN Cashier_Login c ON c.Cashier_ID=s.Cashier_ID JOIN Payment_Method pm ON pm.Payment_Method_ID=s.Payment_Method_ID LEFT JOIN Receipt rc ON rc.Sale_ID=s.Sale_ID ORDER BY s.Sale_ID DESC");
            while (r.next()) {
                T t = new T();
                t.saleId = r.getInt(1);
                t.id = r.getString(2);
                t.time = new java.text.SimpleDateFormat("MMM d, h:mm a").format(r.getTimestamp(3));
                t.cashier = r.getString(4);
                t.method = r.getString(5);
                t.total = r.getDouble(6);
                t.disc = r.getDouble(7);
                t.qty = r.getInt(8);
                if (txFilter.equals("All methods") || t.method.equals(txFilter)) {
                    shown.add(t);
                    m.addRow(new Object[] { t.id, t.time, t.cashier, t.qty, t.method, peso(t.total) });
                }
            }
        } catch (SQLException e) {
            err(e);
        }
        JTable tb = table(m);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bar.setOpaque(false);
        for (String f : new String[] { "All methods", "Cash", "GCash", "Maya" })
            bar.add(tab(f, txFilter.equals(f), () -> {
                txFilter = f;
                showView("transactions");
            }));
        bar.add(btn("View selected", false, () -> {
            int r = tb.getSelectedRow();
            if (r >= 0) {
                T t = shown.get(r);
                JOptionPane.showMessageDialog(this,
                        "Transaction " + t.id + "\nCashier: " + t.cashier + "\n\n"
                                + String.join("\n", saleLines(t.saleId)) + "\n\nMethod: " + t.method + "\nDiscount: "
                                + peso(t.disc) + "\nTotal: " + peso(t.total),
                        "Transaction detail", JOptionPane.PLAIN_MESSAGE);
            }
        }));
        JPanel top = box();
        top.add(L(lbl("Transaction history", 22, true, INK)));
        top.add(L(lbl("Every sale, saved and searchable.", 11, false, MUT)));
        top.add(gap(10));
        top.add(L(bar));
        JPanel body = new JPanel(new BorderLayout(0, 10));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(tableScroll(tb, 420));
        return page("Manage your store", body);
    }

    JComponent discounts() {
        JPanel body = box();
        body.add(L(lbl("Discounts & seasonal offers", 22, true, INK)));
        body.add(L(lbl("Active offers from the Discount table.", 11, false, MUT)));
        body.add(gap(12));
        for (D x : discounts) {
            boolean seasonal = !x.name.toLowerCase().contains("senior") && x.value > 0;
            Rnd c = card();
            if (seasonal) {
                c.setBackground(SAND);
                c.stroke = null;
            }
            String v = x.type.equals("Percentage") ? new DecimalFormat("0.##").format(x.value) + "% off"
                    : peso(x.value) + " off";
            c.add(L(lbl(x.name + " \u00b7 " + v, 15, true, G)));
            c.add(gap(2));
            c.add(L(lbl("Minimum purchase " + peso(x.min) + " \u00b7 Valid " + x.period, 11, false, MUT)));
            body.add(L(c));
            body.add(gap(10));
        }
        return page("Manage your store", body);
    }
}
