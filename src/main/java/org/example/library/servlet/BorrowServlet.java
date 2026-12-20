package org.example.library.servlet;

import com.google.gson.JsonObject;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.library.model.LoginUser;
import org.example.library.util.CreditService;
import org.example.library.util.DbUtil;
import org.example.library.util.JsonUtil;

import java.io.IOException;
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

@WebServlet("/api/borrows")
public class BorrowServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser login = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (login == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        try (Connection conn = DbUtil.getConnection()) {
            syncOverdue(conn);
            String sql = """
                    SELECT br.id, br.book_id, br.reader_id, br.borrow_date, br.return_date, br.actual_return_date,
                           br.status, br.remark,
                           b.name AS book_name, r.name AS reader_name
                    FROM Borrows br
                    JOIN Books b ON br.book_id = b.id
                    JOIN Readers r ON br.reader_id = r.id
                    """;
            if (!login.isAdmin()) {
                if (login.getReaderId() == null) {
                    writeJson(resp, List.of());
                    return;
                }
                sql += " WHERE br.reader_id = ? ";
            }
            sql += " ORDER BY br.id DESC ";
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
                        row.put("readerId", rs.getInt("reader_id"));
                        Date bd = rs.getDate("borrow_date");
                        Date rd = rs.getDate("return_date");
                        Date ard = rs.getDate("actual_return_date");
                        row.put("borrowDate", bd == null ? null : bd.toLocalDate().toString());
                        row.put("returnDate", rd == null ? null : rd.toLocalDate().toString());
                        row.put("actualReturnDate", ard == null ? "" : ard.toLocalDate().toString());
                        row.put("status", rs.getString("status"));
                        row.put("remark", rs.getString("remark"));
                        row.put("bookName", rs.getString("book_name"));
                        row.put("readerName", rs.getString("reader_name"));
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
        int bookId = body.get("bookId").getAsInt();
        int readerId;
        if (login.isAdmin()) {
            readerId = body.get("readerId").getAsInt();
        } else {
            if (login.getReaderId() == null) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                writeJson(resp, Map.of("ok", false, "message", "当前账号未关联读者档案，无法借阅"));
                return;
            }
            readerId = login.getReaderId();
        }
        String borrowDate = body.get("borrowDate").getAsString();
        String returnDate = body.get("returnDate").getAsString();
        String remark = body.has("remark") && !body.get("remark").isJsonNull() ? body.get("remark").getAsString() : null;

        if (!login.isAdmin() && body.has("readerId") && !body.get("readerId").isJsonNull()) {
            int bodyReaderId = body.get("readerId").getAsInt();
            if (bodyReaderId != login.getReaderId()) {
                resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                writeJson(resp, Map.of("ok", false, "message", "只能为自己登记借阅"));
                return;
            }
        }

        try (Connection conn = DbUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement dup = conn.prepareStatement(
                        """
                                SELECT COUNT(*) FROM Borrows
                                WHERE book_id=? AND reader_id=? AND status NOT IN (N'已归还', N'已损失')
                                """)) {
                    dup.setInt(1, bookId);
                    dup.setInt(2, readerId);
                    try (ResultSet rs = dup.executeQuery()) {
                        rs.next();
                    if (rs.getInt(1) > 0) {
                        conn.rollback();
                        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        writeJson(resp, Map.of("ok", false, "message", "该读者尚有此书未归还记录，不可重复借阅"));
                        return;
                    }
                    }
                }

                int stock;
                String bookName = null;
                String bookLocation = null;
                try (PreparedStatement lk = conn.prepareStatement(
                        "SELECT stock, name, location FROM Books WITH (UPDLOCK, ROWLOCK) WHERE id=?")) {
                    lk.setInt(1, bookId);
                    try (ResultSet rs = lk.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                            writeJson(resp, Map.of("ok", false, "message", "图书不存在"));
                            return;
                        }
                        stock = rs.getInt("stock");
                        bookName = rs.getString("name");
                        bookLocation = rs.getString("location");
                    }
                }
                if (stock <= 0) {
                    conn.rollback();
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    writeJson(resp, Map.of("ok", false, "message", "库存不足"));
                    return;
                }

                try {
                    CreditService.checkBorrowAllowed(conn, readerId);
                } catch (IllegalArgumentException ex) {
                    conn.rollback();
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    writeJson(resp, Map.of("ok", false, "message", ex.getMessage()));
                    return;
                }

                LocalDate ret = LocalDate.parse(returnDate);
                LocalDate today = LocalDate.now();
                String status = ret.isBefore(today) ? "逾期" : "借阅中";

                try (PreparedStatement ins = conn.prepareStatement(
                        """
                                INSERT INTO Borrows(book_id, reader_id, borrow_date, return_date, actual_return_date, status, remark)
                                VALUES(?,?,?,?,NULL,?,?)
                                """, Statement.RETURN_GENERATED_KEYS)) {
                    ins.setInt(1, bookId);
                    ins.setInt(2, readerId);
                    ins.setDate(3, Date.valueOf(LocalDate.parse(borrowDate)));
                    ins.setDate(4, Date.valueOf(ret));
                    ins.setString(5, status);
                    ins.setString(6, remark);
                    ins.executeUpdate();
                }

                try (PreparedStatement up = conn.prepareStatement("UPDATE Books SET stock=stock-1 WHERE id=?")) {
                    up.setInt(1, bookId);
                    up.executeUpdate();
                }

                conn.commit();
                writeJson(resp, Map.of(
                        "ok", true,
                        "bookName", bookName == null ? "" : bookName,
                        "location", bookLocation == null ? "" : bookLocation
                ));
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

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        LoginUser u = requireAdmin(req, resp);
        if (u == null) {
            return;
        }
        String idStr = req.getParameter("id");
        if (idStr == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        int id = Integer.parseInt(idStr);
        try (Connection conn = DbUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int bookId = -1;
                String status = null;
                try (PreparedStatement sel = conn.prepareStatement(
                        "SELECT book_id, status FROM Borrows WHERE id=?")) {
                    sel.setInt(1, id);
                    try (ResultSet rs = sel.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            writeJson(resp, Map.of("ok", false, "message", "记录不存在"));
                            return;
                        }
                        bookId = rs.getInt("book_id");
                        status = rs.getString("status");
                    }
                }

                try (PreparedStatement del = conn.prepareStatement("DELETE FROM Borrows WHERE id=?")) {
                    del.setInt(1, id);
                    del.executeUpdate();
                }

                if (!"已归还".equals(status) && !"已损失".equals(status)) {
                    try (PreparedStatement up = conn.prepareStatement("UPDATE Books SET stock=stock+1 WHERE id=?")) {
                        up.setInt(1, bookId);
                        up.executeUpdate();
                    }
                }

                conn.commit();
                writeJson(resp, Map.of("ok", true));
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

    static void syncOverdue(Connection conn) throws Exception {
        List<int[]> toPenalize = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                """
                        SELECT id, reader_id FROM Borrows
                        WHERE status=N'借阅中' AND return_date < CAST(GETDATE() AS DATE)
                        AND credit_penalty_applied=0
                        """)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    toPenalize.add(new int[]{rs.getInt("id"), rs.getInt("reader_id")});
                }
            }
        }
        for (int[] row : toPenalize) {
            CreditService.applyOverduePenalty(conn, row[0], row[1]);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                """
                        UPDATE Borrows SET status=N'逾期'
                        WHERE status=N'借阅中' AND return_date < CAST(GETDATE() AS DATE)
                        """)) {
            ps.executeUpdate();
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

    private static LoginUser requireAdmin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser u = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (u == null || !u.isAdmin()) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            writeJson(resp, Map.of("ok", false, "message", "需要管理员权限"));
            return null;
        }
        return u;
    }
}
