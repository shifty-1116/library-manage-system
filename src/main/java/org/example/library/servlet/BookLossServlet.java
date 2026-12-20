package org.example.library.servlet;

import com.google.gson.JsonObject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.library.model.LoginUser;
import org.example.library.util.DbUtil;
import org.example.library.util.JsonUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@WebServlet("/api/book-losses")
public class BookLossServlet extends HttpServlet {

    private static final Set<String> ADMIN_REASONS = Set.of("自然损坏", "读者损坏", "馆内遗失", "读者遗失");
    private static final Set<String> READER_REASONS = Set.of("读者损坏", "读者遗失");
    private static final Set<String> READER_COMPENSATION_REASONS = Set.of("读者损坏", "读者遗失");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser login = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (login == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        try (Connection conn = DbUtil.getConnection()) {
            String sql = """
                    SELECT bl.id, bl.book_id, bl.reader_id, bl.borrow_id, bl.loss_reason,
                           bl.compensation_amount, bl.reported_by, bl.report_date, bl.remark,
                           b.name AS book_name, b.book_no,
                           r.name AS reader_name,
                           u.username AS reporter_name
                    FROM BookLosses bl
                    JOIN Books b ON bl.book_id = b.id
                    LEFT JOIN Readers r ON bl.reader_id = r.id
                    JOIN Users u ON bl.reported_by = u.id
                    """;
            if (!login.isAdmin()) {
                if (login.getReaderId() == null) {
                    writeJson(resp, List.of());
                    return;
                }
                sql += " WHERE bl.reader_id = ? ";
            }
            sql += " ORDER BY bl.id DESC ";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                if (!login.isAdmin()) {
                    ps.setInt(1, login.getReaderId());
                }
                try (ResultSet rs = ps.executeQuery()) {
                    List<Map<String, Object>> list = new ArrayList<>();
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>();
                        row.put("id", rs.getInt("id"));
                        row.put("bookId", rs.getInt("book_id"));
                        row.put("readerId", rs.getObject("reader_id"));
                        row.put("borrowId", rs.getObject("borrow_id"));
                        row.put("lossReason", rs.getString("loss_reason"));
                        BigDecimal amount = rs.getBigDecimal("compensation_amount");
                        row.put("compensationAmount", amount == null ? 0.0 : amount.doubleValue());
                        row.put("reportedBy", rs.getInt("reported_by"));
                        java.sql.Timestamp ts = rs.getTimestamp("report_date");
                        row.put("reportDate", ts == null ? null : ts.toLocalDateTime().toString().replace('T', ' '));
                        row.put("remark", rs.getString("remark"));
                        row.put("bookName", rs.getString("book_name"));
                        row.put("bookNo", rs.getString("book_no"));
                        row.put("readerName", rs.getString("reader_name"));
                        row.put("reporterName", rs.getString("reporter_name"));
                        list.add(row);
                    }
                    writeJson(resp, list);
                }
            }
        } catch (Exception e) {
            error(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser login = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (login == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            writeJson(resp, Map.of("ok", false, "message", "未登录"));
            return;
        }

        JsonObject body = JsonUtil.GSON.fromJson(readBody(req), JsonObject.class);
        String lossReason = body.get("lossReason").getAsString();
        String remark = body.has("remark") && !body.get("remark").isJsonNull() ? body.get("remark").getAsString() : null;

        try (Connection conn = DbUtil.getConnection()) {
            BorrowServlet.syncOverdue(conn);
            conn.setAutoCommit(false);
            try {
                Map<String, Object> result;
                if (login.isAdmin()) {
                    result = reportAsAdmin(conn, login, body, lossReason, remark);
                } else {
                    result = reportAsReader(conn, login, body, lossReason, remark);
                }
                if (result.containsKey("error")) {
                    conn.rollback();
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    writeJson(resp, result);
                    return;
                }
                conn.commit();
                writeJson(resp, result);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            error(resp, e);
        }
    }

    private Map<String, Object> reportAsAdmin(Connection conn, LoginUser login, JsonObject body,
                                              String lossReason, String remark) throws Exception {
        if (!ADMIN_REASONS.contains(lossReason)) {
            return Map.of("ok", false, "message", "无效的损失原因");
        }

        int bookId = body.get("bookId").getAsInt();
        String lossType = body.get("lossType").getAsString();
        if (!"shelf".equals(lossType) && !"borrowed".equals(lossType)) {
            return Map.of("ok", false, "message", "无效的损失类型");
        }

        String bookName;
        double price;
        int stock;
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT name, price, stock FROM Books WITH (UPDLOCK, ROWLOCK) WHERE id=?")) {
            ps.setInt(1, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Map.of("ok", false, "message", "图书不存在");
                }
                bookName = rs.getString("name");
                BigDecimal p = rs.getBigDecimal("price");
                price = p == null ? 0.0 : p.doubleValue();
                stock = rs.getInt("stock");
            }
        }

        Integer borrowId = null;
        Integer readerId = null;
        String readerName = null;

        if ("borrowed".equals(lossType)) {
            if (!body.has("borrowId") || body.get("borrowId").isJsonNull()) {
                return Map.of("ok", false, "message", "请选择借阅记录");
            }
            borrowId = body.get("borrowId").getAsInt();
            try (PreparedStatement ps = conn.prepareStatement(
                    """
                            SELECT br.id, br.reader_id, br.status, r.name AS reader_name
                            FROM Borrows br
                            JOIN Readers r ON br.reader_id = r.id
                            WHERE br.id=? AND br.book_id=? AND br.status <> N'已归还' AND br.status <> N'已损失'
                            """)) {
                ps.setInt(1, borrowId);
                ps.setInt(2, bookId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Map.of("ok", false, "message", "借阅记录无效或已结束");
                    }
                    readerId = rs.getInt("reader_id");
                    readerName = rs.getString("reader_name");
                }
            }
            closeBorrowAsLoss(conn, borrowId);
        } else {
            if (stock <= 0) {
                return Map.of("ok", false, "message", "在架库存不足，无法上报在架图书损失");
            }
            try (PreparedStatement ps = conn.prepareStatement("UPDATE Books SET stock=stock-1 WHERE id=?")) {
                ps.setInt(1, bookId);
                ps.executeUpdate();
            }
            if (READER_COMPENSATION_REASONS.contains(lossReason)) {
                if (body.has("readerId") && !body.get("readerId").isJsonNull()) {
                    readerId = body.get("readerId").getAsInt();
                    readerName = loadReaderName(conn, readerId);
                    if (readerName == null) {
                        return Map.of("ok", false, "message", "读者不存在");
                    }
                }
            }
        }

        double compensation = READER_COMPENSATION_REASONS.contains(lossReason) ? price : 0.0;
        insertLossRecord(conn, bookId, readerId, borrowId, lossReason, compensation, login.getId(), remark);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("bookName", bookName);
        result.put("lossReason", lossReason);
        result.put("compensationAmount", compensation);
        result.put("needsCompensation", compensation > 0);
        result.put("readerName", readerName == null ? "" : readerName);
        result.put("isAdmin", true);
        return result;
    }

    private Map<String, Object> reportAsReader(Connection conn, LoginUser login, JsonObject body,
                                               String lossReason, String remark) throws Exception {
        if (!READER_REASONS.contains(lossReason)) {
            return Map.of("ok", false, "message", "读者只能选择：读者损坏、读者遗失");
        }
        if (login.getReaderId() == null) {
            return Map.of("ok", false, "message", "当前账号未关联读者档案");
        }

        if (!body.has("borrowId") || body.get("borrowId").isJsonNull()) {
            return Map.of("ok", false, "message", "请选择借阅记录");
        }
        int borrowId = body.get("borrowId").getAsInt();

        int bookId;
        int readerIdDb;
        String bookName;
        double price;
        try (PreparedStatement ps = conn.prepareStatement(
                """
                        SELECT br.book_id, br.reader_id, b.name, b.price
                        FROM Borrows br
                        JOIN Books b ON br.book_id = b.id
                        WHERE br.id=? AND br.status <> N'已归还' AND br.status <> N'已损失'
                        """)) {
            ps.setInt(1, borrowId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Map.of("ok", false, "message", "借阅记录无效或已结束");
                }
                bookId = rs.getInt("book_id");
                readerIdDb = rs.getInt("reader_id");
                bookName = rs.getString("name");
                BigDecimal p = rs.getBigDecimal("price");
                price = p == null ? 0.0 : p.doubleValue();
            }
        }

        if (readerIdDb != login.getReaderId()) {
            return Map.of("ok", false, "message", "只能对自己借阅的图书上报损失");
        }

        closeBorrowAsLoss(conn, borrowId);
        double compensation = price;
        insertLossRecord(conn, bookId, login.getReaderId(), borrowId, lossReason, compensation, login.getId(), remark);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", true);
        result.put("bookName", bookName);
        result.put("lossReason", lossReason);
        result.put("compensationAmount", compensation);
        result.put("needsCompensation", true);
        result.put("readerName", loadReaderName(conn, login.getReaderId()));
        result.put("isAdmin", false);
        return result;
    }

    private void closeBorrowAsLoss(Connection conn, int borrowId) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(
                """
                        UPDATE Borrows SET actual_return_date=?, status=N'已损失'
                        WHERE id=? AND status <> N'已归还' AND status <> N'已损失'
                        """)) {
            ps.setDate(1, Date.valueOf(LocalDate.now()));
            ps.setInt(2, borrowId);
            int n = ps.executeUpdate();
            if (n == 0) {
                throw new IllegalStateException("更新借阅记录失败");
            }
        }
    }

    private void insertLossRecord(Connection conn, int bookId, Integer readerId, Integer borrowId,
                                  String lossReason, double compensation, int reportedBy, String remark) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(
                """
                        INSERT INTO BookLosses(book_id, reader_id, borrow_id, loss_reason, compensation_amount, reported_by, report_date, remark)
                        VALUES(?,?,?,?,?,?,GETDATE(),?)
                        """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, bookId);
            if (readerId == null) {
                ps.setNull(2, java.sql.Types.INTEGER);
            } else {
                ps.setInt(2, readerId);
            }
            if (borrowId == null) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, borrowId);
            }
            ps.setString(4, lossReason);
            ps.setBigDecimal(5, BigDecimal.valueOf(compensation));
            ps.setInt(6, reportedBy);
            ps.setString(7, remark);
            ps.executeUpdate();
        }
    }

    private String loadReaderName(Connection conn, int readerId) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT name FROM Readers WHERE id=?")) {
            ps.setInt(1, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("name") : null;
            }
        }
    }

    private static String readBody(HttpServletRequest req) throws IOException {
        return new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void writeJson(HttpServletResponse resp, Object o) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(JsonUtil.GSON.toJson(o));
    }

    private static void error(HttpServletResponse resp, Exception e) throws IOException {
        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        writeJson(resp, Map.of("ok", false, "message", e.getMessage()));
    }
}
