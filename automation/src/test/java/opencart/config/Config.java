package opencart.config;

/**
 * Test configuration. Defaults match a XAMPP install on Windows.
 * Override any value without touching code:  mvn test -Dbase.url=http://localhost:8080
 */
public final class Config {
    private Config() { }

    private static String get(String key, String def) {
        String v = System.getProperty(key);
        if (v == null || v.isBlank()) v = System.getenv(key.toUpperCase().replace('.', '_'));
        return (v == null || v.isBlank()) ? def : v;
    }

    public static final String BASE_URL = get("base.url", "http://localhost/opencart").replaceAll("/+$", "");
    public static final String ADMIN_USER = get("admin.user", "admin");
    public static final String ADMIN_PASSWORD = get("admin.password", "Admin@123");
    public static final String DEFAULT_PASSWORD = "Test@1234";

    public static final String DB_URL = get("db.url", "jdbc:mysql://localhost:3306/opencart");
    public static final String DB_USER = get("db.user", "root");
    public static final String DB_PASSWORD = get("db.password", "");
    public static final String DB_PREFIX = get("db.prefix", "oc_");

    /** Port of the built-in mail catcher; the store's SMTP settings point here (environment/test_data.sql). */
    public static final int MAIL_PORT = Integer.parseInt(get("mail.port", "1025"));

    public static final boolean HEADLESS = Boolean.parseBoolean(get("headless", "false"));
    public static final int WAIT_SECONDS = Integer.parseInt(get("wait.seconds", "10"));
}
