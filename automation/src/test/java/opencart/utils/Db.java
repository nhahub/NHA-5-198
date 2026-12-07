package opencart.utils;

import opencart.config.Config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small JDBC helper so tests can check preconditions and back-end results. "{p}" = table prefix (oc_). */
public final class Db {
    private static Connection conn;

    private Db() { }

    private static synchronized Connection connection() throws SQLException {
        if (conn == null || conn.isClosed()) {
            conn = DriverManager.getConnection(Config.DB_URL, Config.DB_USER, Config.DB_PASSWORD);
        }
        return conn;
    }

    public static List<Map<String, Object>> query(String sql, Object... args) {
        String real = sql.replace("{p}", Config.DB_PREFIX);
        try (PreparedStatement ps = connection().prepareStatement(real)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                List<Map<String, Object>> rows = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int c = 1; c <= md.getColumnCount(); c++) {
                        Object v = rs.getObject(c);
                        // MySQL TINYINT(1) columns (status, default, notify) come back as Boolean: keep them as 1 / 0
                        if (v instanceof Boolean b) v = b ? 1 : 0;
                        row.put(md.getColumnLabel(c), v);
                    }
                    rows.add(row);
                }
                return rows;
            }
        } catch (SQLException e) {
            throw new RuntimeException("DB query failed: " + real + " -> " + e.getMessage(), e);
        }
    }

    public static Map<String, Object> one(String sql, Object... args) {
        List<Map<String, Object>> rows = query(sql, args);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** First column of the first row as a long (e.g. COUNT(*)); 0 when no row. */
    public static long number(String sql, Object... args) {
        Map<String, Object> row = one(sql, args);
        if (row == null) return 0;
        Object v = row.values().iterator().next();
        return v == null ? 0 : Long.parseLong(v.toString().split("\\.")[0]);
    }

    public static String text(String sql, Object... args) {
        Map<String, Object> row = one(sql, args);
        if (row == null) return null;
        Object v = row.values().iterator().next();
        return v == null ? null : v.toString();
    }
}
