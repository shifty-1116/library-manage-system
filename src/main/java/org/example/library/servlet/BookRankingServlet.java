package org.example.library.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.library.model.LoginUser;
import org.example.library.util.DbUtil;
import org.example.library.util.JsonUtil;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 全库图书借阅次数排行（不受借阅列表按角色过滤的影响），供首页「图书热门排行」使用。
 */
@WebServlet("/api/stats/book-rankings")
public class BookRankingServlet extends HttpServlet {

    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser login = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (login == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        int limit = DEFAULT_LIMIT;
        try {
            String p = req.getParameter("limit");
            if (p != null && !p.isBlank()) {
                limit = Integer.parseInt(p.trim());
                if (limit < 1) {
                    limit = DEFAULT_LIMIT;
                }
                if (limit > MAX_LIMIT) {
                    limit = MAX_LIMIT;
                }
            }
        } catch (NumberFormatException ignored) {
            limit = DEFAULT_LIMIT;
        }

        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     """
                             SELECT TOP (?) b.id AS book_id, b.name, b.author, COUNT(br.id) AS cnt
                             FROM Borrows br
                             INNER JOIN Books b ON br.book_id = b.id
                             GROUP BY b.id, b.name, b.author
                             ORDER BY cnt DESC, b.id ASC
                             """)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Map<String, Object>> list = new ArrayList<>();
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("bookId", rs.getInt("book_id"));
                    row.put("name", rs.getString("name"));
                    row.put("author", rs.getString("author"));
                    row.put("count", rs.getInt("cnt"));
                    list.add(row);
                }
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write(JsonUtil.GSON.toJson(list));
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write(JsonUtil.GSON.toJson(
                    Map.of("ok", false, "message", e.getMessage())));
        }
    }
}
