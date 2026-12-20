package org.example.library.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public final class NoGenerator {

    private NoGenerator() {
    }

    public static String nextBookNo(Connection conn) throws Exception {
        return nextSequentialNo(conn, "Books", "book_no", "B");
    }

    public static String nextReaderNo(Connection conn) throws Exception {
        return nextSequentialNo(conn, "Readers", "reader_no", "R");
    }

    private static String nextSequentialNo(Connection conn, String table, String column, String prefix) throws Exception {
        String sql = String.format(
                "SELECT ISNULL(MAX(CAST(SUBSTRING(%s, 2, 10) AS INT)), 0) AS mx FROM %s WHERE %s LIKE ?",
                column, table, column);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                int n = rs.getInt("mx") + 1;
                return prefix + String.format("%03d", n);
            }
        }
    }
}
