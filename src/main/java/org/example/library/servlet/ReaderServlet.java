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
import org.example.library.util.NoGenerator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/readers")
public class ReaderServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser login = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (login == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        try (Connection conn = DbUtil.getConnection()) {
            List<Map<String, Object>> list = new ArrayList<>();
            if (login.isAdmin()) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id, reader_no, name, gender, phone, email, department, address, avatar, created_at, credit_score, borrow_ban_until FROM Readers ORDER BY id");
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapReaderRow(rs));
                    }
                }
            } else {
                if (login.getReaderId() == null) {
                    writeJson(resp, list);
                    return;
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id, reader_no, name, gender, phone, email, department, address, avatar, created_at, credit_score, borrow_ban_until FROM Readers WHERE id=?")) {
                    ps.setInt(1, login.getReaderId());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            list.add(mapReaderRow(rs));
                        }
                    }
                }
            }
            writeJson(resp, list);
        } catch (Exception e) {
            error(resp, e);
        }
    }

    private static Map<String, Object> mapReaderRow(ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", rs.getInt("id"));
        row.put("reader_no", rs.getString("reader_no"));
        row.put("name", rs.getString("name"));
        row.put("gender", rs.getString("gender"));
        row.put("phone", rs.getString("phone"));
        row.put("email", rs.getString("email"));
        row.put("department", rs.getString("department"));
        row.put("address", rs.getString("address"));
        row.put("avatar", rs.getString("avatar"));
        row.put("created_at", rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toString());
        row.put("credit_score", rs.getInt("credit_score"));
        java.sql.Date banUntil = rs.getDate("borrow_ban_until");
        row.put("borrow_ban_until", banUntil == null ? null : banUntil.toLocalDate().toString());
        return row;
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
        try (Connection conn = DbUtil.getConnection()) {
            if (login.isAdmin()) {
                saveAdmin(conn, body);
            } else {
                saveSelf(conn, login, body);
            }
            writeJson(resp, Map.of("ok", true));
        } catch (IllegalArgumentException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            writeJson(resp, Map.of("ok", false, "message", ex.getMessage()));
        } catch (Exception e) {
            error(resp, e);
        }
    }

    private static void saveAdmin(Connection conn, JsonObject body) throws Exception {
        String name = body.get("name").getAsString();
        String gender = body.get("gender").getAsString();
        String phone = body.has("phone") && !body.get("phone").isJsonNull() ? body.get("phone").getAsString() : null;
        String email = body.has("email") && !body.get("email").isJsonNull() ? body.get("email").getAsString() : null;
        String department = body.has("department") && !body.get("department").isJsonNull() ? body.get("department").getAsString() : null;
        String address = body.has("address") && !body.get("address").isJsonNull() ? body.get("address").getAsString() : null;
        String avatar = body.has("avatar") && !body.get("avatar").isJsonNull() ? body.get("avatar").getAsString() : null;

        if (body.has("id") && !body.get("id").isJsonNull()) {
            int id = body.get("id").getAsInt();
            String readerNo;
            try (PreparedStatement sel = conn.prepareStatement("SELECT reader_no FROM Readers WHERE id=?")) {
                sel.setInt(1, id);
                try (ResultSet rs = sel.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("读者不存在");
                    }
                    readerNo = rs.getString("reader_no");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    """
                            UPDATE Readers SET reader_no=?, name=?, gender=?, phone=?, email=?, department=?, address=?, avatar=?
                            WHERE id=?
                            """)) {
                ps.setString(1, readerNo);
                ps.setString(2, name);
                ps.setString(3, gender);
                ps.setString(4, phone);
                ps.setString(5, email);
                ps.setString(6, department);
                ps.setString(7, address);
                ps.setString(8, avatar);
                ps.setInt(9, id);
                ps.executeUpdate();
            }
            if (body.has("credit_score") && !body.get("credit_score").isJsonNull()) {
                int creditScore = body.get("credit_score").getAsInt();
                CreditService.applyAdminScoreChange(conn, id, creditScore);
            }
        } else {
            String readerNo = NoGenerator.nextReaderNo(conn);
            try (PreparedStatement ps = conn.prepareStatement(
                    """
                            INSERT INTO Readers(reader_no, name, gender, phone, email, department, address, avatar)
                            VALUES(?,?,?,?,?,?,?,?)
                            """, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, readerNo);
                ps.setString(2, name);
                ps.setString(3, gender);
                ps.setString(4, phone);
                ps.setString(5, email);
                ps.setString(6, department);
                ps.setString(7, address);
                ps.setString(8, avatar);
                ps.executeUpdate();
            }
        }
    }

    private static void saveSelf(Connection conn, LoginUser login, JsonObject body) throws Exception {
        if (login.getReaderId() == null) {
            throw new IllegalArgumentException("当前账号未关联读者档案，无法修改");
        }
        if (!body.has("id") || body.get("id").isJsonNull()) {
            throw new IllegalArgumentException("缺少读者 id");
        }
        int id = body.get("id").getAsInt();
        if (id != login.getReaderId()) {
            throw new IllegalArgumentException("只能修改本人读者信息");
        }
        String existingNo;
        try (PreparedStatement ps = conn.prepareStatement("SELECT reader_no FROM Readers WHERE id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("读者不存在");
                }
                existingNo = rs.getString("reader_no");
            }
        }

        String name = body.get("name").getAsString();
        String gender = body.get("gender").getAsString();
        String phone = body.has("phone") && !body.get("phone").isJsonNull() ? body.get("phone").getAsString() : null;
        String email = body.has("email") && !body.get("email").isJsonNull() ? body.get("email").getAsString() : null;
        String department = body.has("department") && !body.get("department").isJsonNull() ? body.get("department").getAsString() : null;
        String address = body.has("address") && !body.get("address").isJsonNull() ? body.get("address").getAsString() : null;
        String avatar = body.has("avatar") && !body.get("avatar").isJsonNull() ? body.get("avatar").getAsString() : null;

        try (PreparedStatement ps = conn.prepareStatement(
                """
                        UPDATE Readers SET reader_no=?, name=?, gender=?, phone=?, email=?, department=?, address=?, avatar=?
                        WHERE id=?
                        """)) {
            ps.setString(1, existingNo);
            ps.setString(2, name);
            ps.setString(3, gender);
            ps.setString(4, phone);
            ps.setString(5, email);
            ps.setString(6, department);
            ps.setString(7, address);
            ps.setString(8, avatar);
            ps.setInt(9, id);
            ps.executeUpdate();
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
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Readers WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            writeJson(resp, Map.of("ok", true));
        } catch (Exception e) {
            error(resp, e);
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
