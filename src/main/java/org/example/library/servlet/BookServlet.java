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
import org.example.library.util.NoGenerator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/books")
public class BookServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     """
                             SELECT b.id, b.book_no, b.name, b.author, b.publisher, b.publish_date, b.price, b.stock,
                                    b.cover, b.description, b.location, c.name AS category_name
                             FROM Books b
                             LEFT JOIN Categories c ON b.category_id = c.id
                             ORDER BY b.id
                             """)) {
            try (ResultSet rs = ps.executeQuery()) {
                List<Map<String, Object>> list = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getInt("id"));
                    row.put("book_no", rs.getString("book_no"));
                    row.put("name", rs.getString("name"));
                    row.put("author", rs.getString("author"));
                    row.put("publisher", rs.getString("publisher"));
                    Date pd = rs.getDate("publish_date");
                    row.put("publishDate", pd == null ? null : pd.toLocalDate().toString());
                    row.put("price", rs.getBigDecimal("price") == null ? null : rs.getBigDecimal("price").doubleValue());
                    row.put("stock", rs.getInt("stock"));
                    row.put("cover", rs.getString("cover"));
                    row.put("desc", rs.getString("description"));
                    row.put("location", rs.getString("location"));
                    row.put("category", rs.getString("category_name"));
                    list.add(row);
                }
                writeJson(resp, list);
            }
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
        String author = body.get("author").getAsString();
        String publisher = body.get("publisher").getAsString();
        String publishDate = body.get("publishDate").getAsString();
        double price = body.get("price").getAsDouble();
        int stock = body.get("stock").getAsInt();
        String categoryName = body.get("category").getAsString();
        String desc = body.has("desc") && !body.get("desc").isJsonNull() ? body.get("desc").getAsString() : null;
        String cover = body.has("cover") && !body.get("cover").isJsonNull() ? body.get("cover").getAsString() : null;
        String location = body.has("location") && !body.get("location").isJsonNull() ? body.get("location").getAsString() : null;

        try (Connection conn = DbUtil.getConnection()) {
            Integer categoryId = resolveCategoryId(conn, categoryName);
            if (categoryId == null) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                writeJson(resp, Map.of("ok", false, "message", "分类不存在: " + categoryName));
                return;
            }

            if (body.has("id") && !body.get("id").isJsonNull()) {
                int id = body.get("id").getAsInt();
                String bookNo;
                try (PreparedStatement sel = conn.prepareStatement("SELECT book_no FROM Books WHERE id=?")) {
                    sel.setInt(1, id);
                    try (ResultSet rs = sel.executeQuery()) {
                        if (!rs.next()) {
                            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                            writeJson(resp, Map.of("ok", false, "message", "图书不存在"));
                            return;
                        }
                        bookNo = rs.getString("book_no");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        """
                                UPDATE Books SET book_no=?, name=?, author=?, publisher=?, publish_date=?, price=?,
                                category_id=?, stock=?, cover=?, description=?, location=? WHERE id=?
                                """)) {
                    ps.setString(1, bookNo);
                    ps.setString(2, name);
                    ps.setString(3, author);
                    ps.setString(4, publisher);
                    ps.setDate(5, Date.valueOf(publishDate));
                    ps.setDouble(6, price);
                    ps.setInt(7, categoryId);
                    ps.setInt(8, stock);
                    ps.setString(9, cover);
                    ps.setString(10, desc);
                    ps.setString(11, location);
                    ps.setInt(12, id);
                    ps.executeUpdate();
                }
            } else {
                String bookNo = NoGenerator.nextBookNo(conn);
                try (PreparedStatement ps = conn.prepareStatement(
                        """
                                INSERT INTO Books(book_no, name, author, publisher, publish_date, price, category_id, stock, cover, description, location)
                                VALUES(?,?,?,?,?,?,?,?,?,?,?)
                                """, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, bookNo);
                    ps.setString(2, name);
                    ps.setString(3, author);
                    ps.setString(4, publisher);
                    ps.setDate(5, Date.valueOf(publishDate));
                    ps.setDouble(6, price);
                    ps.setInt(7, categoryId);
                    ps.setInt(8, stock);
                    ps.setString(9, cover);
                    ps.setString(10, desc);
                    ps.setString(11, location);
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
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Books WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            writeJson(resp, Map.of("ok", true));
        } catch (Exception e) {
            error(resp, e);
        }
    }

    private static Integer resolveCategoryId(Connection conn, String categoryName) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM Categories WHERE name=?")) {
            ps.setString(1, categoryName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        }
        return null;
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
