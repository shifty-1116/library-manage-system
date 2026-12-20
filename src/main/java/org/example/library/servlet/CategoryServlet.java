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
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/categories")
public class CategoryServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT id, name, description, created_at FROM Categories ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            List<Map<String, Object>> list = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("name", rs.getString("name"));
                row.put("desc", rs.getString("description"));
                row.put("created_at", rs.getTimestamp("created_at") == null ? null : rs.getTimestamp("created_at").toString());
                list.add(row);
            }
            writeJson(resp, list);
        } catch (Exception e) {
            error(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        LoginUser u = requireAdmin(req, resp);
        if (u == null) {
            return;
        }
        JsonObject body = JsonUtil.GSON.fromJson(readBody(req), JsonObject.class);
        String name = body.get("name").getAsString();
        String desc = body.has("desc") && !body.get("desc").isJsonNull() ? body.get("desc").getAsString() : null;

        try (Connection conn = DbUtil.getConnection()) {
            if (body.has("id") && !body.get("id").isJsonNull()) {
                int id = body.get("id").getAsInt();
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE Categories SET name=?, description=? WHERE id=?")) {
                    ps.setString(1, name);
                    ps.setString(2, desc);
                    ps.setInt(3, id);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO Categories(name, description) VALUES(?,?)")) {
                    ps.setString(1, name);
                    ps.setString(2, desc);
                    ps.executeUpdate();
                }
            }
            writeJson(resp, Map.of("ok", true));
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
            try (PreparedStatement cnt = conn.prepareStatement("SELECT COUNT(*) FROM Books WHERE category_id=?")) {
                cnt.setInt(1, id);
                try (ResultSet rs = cnt.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        writeJson(resp, Map.of("ok", false, "message", "该分类下还有图书，无法删除"));
                        return;
                    }
                }
            }
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM Categories WHERE id=?")) {
                del.setInt(1, id);
                del.executeUpdate();
            }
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
