package org.example.library.servlet;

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
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.Map;

@WebServlet("/api/borrow/return")
public class ReturnBorrowServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser login = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (login == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            writeJson(resp, Map.of("ok", false, "message", "未登录"));
            return;
        }

        String idStr = req.getParameter("id");
        if (idStr == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        int borrowId = Integer.parseInt(idStr);

        try (Connection conn = DbUtil.getConnection()) {
            BorrowServlet.syncOverdue(conn);

            int readerIdDb = -1;
            int bookId = -1;
            String status = null;
            String bookName = null;
            String bookLocation = null;
            java.sql.Date dueDate = null;
            try (PreparedStatement sel = conn.prepareStatement(
                    """
                            SELECT br.reader_id, br.book_id, br.status, br.return_date, b.name, b.location
                            FROM Borrows br
                            JOIN Books b ON br.book_id = b.id
                            WHERE br.id=?
                            """)) {
                sel.setInt(1, borrowId);
                try (ResultSet rs = sel.executeQuery()) {
                    if (!rs.next()) {
                        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        writeJson(resp, Map.of("ok", false, "message", "借阅记录不存在"));
                        return;
                    }
                    readerIdDb = rs.getInt("reader_id");
                    bookId = rs.getInt("book_id");
                    status = rs.getString("status");
                    dueDate = rs.getDate("return_date");
                    bookName = rs.getString("name");
                    bookLocation = rs.getString("location");
                }
            }

            if ("已归还".equals(status) || "已损失".equals(status)) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                writeJson(resp, Map.of("ok", false, "message", "该记录已结束"));
                return;
            }

            if (!login.isAdmin()) {
                if (login.getReaderId() == null || readerIdDb != login.getReaderId()) {
                    resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    writeJson(resp, Map.of("ok", false, "message", "只能归还本人借阅"));
                    return;
                }
            }

            conn.setAutoCommit(false);
            try {
                LocalDate today = LocalDate.now();
                try (PreparedStatement up = conn.prepareStatement(
                        """
                                UPDATE Borrows SET actual_return_date=?, status=N'已归还'
                                WHERE id=? AND status <> N'已归还'
                                """)) {
                    up.setDate(1, Date.valueOf(today));
                    up.setInt(2, borrowId);
                    int n = up.executeUpdate();
                    if (n == 0) {
                        conn.rollback();
                        writeJson(resp, Map.of("ok", false, "message", "更新失败"));
                        return;
                    }
                }
                try (PreparedStatement up = conn.prepareStatement("UPDATE Books SET stock=stock+1 WHERE id=?")) {
                    up.setInt(1, bookId);
                    up.executeUpdate();
                }
                LocalDate due = dueDate == null ? null : dueDate.toLocalDate();
                CreditService.applyOnTimeReturnBonus(conn, readerIdDb, due, today);
                conn.commit();
                Map<String, Object> creditInfo = CreditService.getCreditInfo(conn, readerIdDb);
                writeJson(resp, Map.of(
                        "ok", true,
                        "bookName", bookName == null ? "" : bookName,
                        "location", bookLocation == null ? "" : bookLocation,
                        "creditScore", creditInfo.getOrDefault("creditScore", 100)
                ));
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            writeJson(resp, Map.of("ok", false, "message", e.getMessage()));
        }
    }

    private static void writeJson(HttpServletResponse resp, Object o) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(JsonUtil.GSON.toJson(o));
    }
}
