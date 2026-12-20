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

@WebServlet(urlPatterns = {"/api/login", "/api/register", "/api/logout", "/api/me", "/api/change-password", "/api/self-change-password"})
public class AuthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getServletPath();
        if ("/api/me".equals(path)) {
            handleMe(req, resp);
            return;
        }
        resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getServletPath();
        switch (path) {
            case "/api/login" -> handleLogin(req, resp);
            case "/api/register" -> handleRegister(req, resp);
            case "/api/logout" -> handleLogout(req, resp);
            case "/api/change-password" -> handleChangePassword(req, resp);
            case "/api/self-change-password" -> handleSelfChangePassword(req, resp);
            default -> resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        }
    }

    private static String readBody(HttpServletRequest req) throws IOException {
        return new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void writeJson(HttpServletResponse resp, Object o) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(JsonUtil.GSON.toJson(o));
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonObject body = JsonUtil.GSON.fromJson(readBody(req), JsonObject.class);
        String username = body.get("username").getAsString();
        String password = body.get("password").getAsString();
        String captcha = body.has("captcha") ? body.get("captcha").getAsString().trim().toUpperCase() : "";

        HttpSession session = req.getSession(false);
        String sessionCaptcha = session == null ? null : (String) session.getAttribute("captchaCode");
        if (session != null) {
            session.removeAttribute("captchaCode");
        }
        if (sessionCaptcha == null || !sessionCaptcha.equalsIgnoreCase(captcha)) {
            writeJson(resp, java.util.Map.of("ok", false, "message", "验证码错误"));
            return;
        }

        try (Connection conn = DbUtil.getConnection()) {
            Integer userId = null;
            String role = null;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, password, role FROM Users WHERE username=?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        writeJson(resp, java.util.Map.of("ok", false, "message", "账号或密码错误"));
                        return;
                    }
                    if (!password.equals(rs.getString("password"))) {
                        writeJson(resp, java.util.Map.of("ok", false, "message", "账号或密码错误"));
                        return;
                    }
                    userId = rs.getInt("id");
                    role = rs.getString("role");
                }
            }

            Integer readerId = null;
            try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM Readers WHERE name=?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        readerId = rs.getInt("id");
                    }
                }
            }

            HttpSession loginSession = req.getSession(true);
            loginSession.setAttribute("loginUser", new LoginUser(userId, username, role, readerId));

            java.util.Map<String, Object> userMap = new java.util.LinkedHashMap<>();
            userMap.put("id", userId);
            userMap.put("username", username);
            userMap.put("role", role);
            userMap.put("readerId", readerId);
            if (readerId != null) {
                BorrowServlet.syncOverdue(conn);
                java.util.Map<String, Object> creditInfo = CreditService.getCreditInfo(conn, readerId);
                userMap.putAll(creditInfo);
            }
            java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
            payload.put("ok", true);
            payload.put("user", userMap);
            writeJson(resp, payload);
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            writeJson(resp, java.util.Map.of("ok", false, "message", e.getMessage()));
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonObject body = JsonUtil.GSON.fromJson(readBody(req), JsonObject.class);
        String username = body.get("username").getAsString();
        String password = body.get("password").getAsString();

        try (Connection conn = DbUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement chk = conn.prepareStatement("SELECT 1 FROM Users WHERE username=?")) {
                    chk.setString(1, username);
                    try (ResultSet rs = chk.executeQuery()) {
                        if (rs.next()) {
                            conn.rollback();
                            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                            writeJson(resp, java.util.Map.of("ok", false, "message", "用户名已存在"));
                            return;
                        }
                    }
                }

                int userId;
                try (PreparedStatement ins = conn.prepareStatement(
                        "INSERT INTO Users(username, password, role) VALUES(?,?,N'读者')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ins.setString(1, username);
                    ins.setString(2, password);
                    ins.executeUpdate();
                    try (ResultSet keys = ins.getGeneratedKeys()) {
                        keys.next();
                        userId = keys.getInt(1);
                    }
                }

                String readerNo = NoGenerator.nextReaderNo(conn);

                int readerId;
                try (PreparedStatement ins = conn.prepareStatement(
                        "INSERT INTO Readers(reader_no, name, gender) VALUES(?,?,N'男')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ins.setString(1, readerNo);
                    ins.setString(2, username);
                    ins.executeUpdate();
                    try (ResultSet keys = ins.getGeneratedKeys()) {
                        keys.next();
                        readerId = keys.getInt(1);
                    }
                }

                conn.commit();
                java.util.Map<String, Object> userMap = new java.util.LinkedHashMap<>();
                userMap.put("id", userId);
                userMap.put("username", username);
                userMap.put("role", "读者");
                userMap.put("readerId", readerId);
                userMap.put("readerNo", readerNo);
                java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
                payload.put("ok", true);
                payload.put("user", userMap);
                writeJson(resp, payload);
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            writeJson(resp, java.util.Map.of("ok", false, "message", e.getMessage()));
        }
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        writeJson(resp, java.util.Map.of("ok", true));
    }

    private void handleMe(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser u = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (u == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            writeJson(resp, java.util.Map.of("ok", false));
            return;
        }
        String avatar = null;
        try (Connection conn = DbUtil.getConnection()) {
            if (u.getReaderId() != null) {
                try (PreparedStatement ps = conn.prepareStatement("SELECT avatar FROM Readers WHERE id=?")) {
                    ps.setInt(1, u.getReaderId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            avatar = rs.getString("avatar");
                        }
                    }
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement("SELECT avatar FROM Readers WHERE name=?")) {
                    ps.setString(1, u.getUsername());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            avatar = rs.getString("avatar");
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        java.util.Map<String, Object> user = new java.util.LinkedHashMap<>();
        user.put("id", u.getId());
        user.put("username", u.getUsername());
        user.put("role", u.getRole());
        user.put("readerId", u.getReaderId());
        user.put("avatar", avatar);
        writeJson(resp, java.util.Map.of("ok", true, "user", user));
    }

    private void handleChangePassword(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        JsonObject body = JsonUtil.GSON.fromJson(readBody(req), JsonObject.class);
        String adminUsername = body.get("adminUsername").getAsString().trim();
        String adminPassword = body.get("adminPassword").getAsString();
        String username = body.get("username").getAsString().trim();
        String newPassword = body.get("newPassword").getAsString();

        if (adminUsername.isEmpty() || adminPassword.isEmpty() || username.isEmpty() || newPassword.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            writeJson(resp, java.util.Map.of("ok", false, "message", "请填写完整信息"));
            return;
        }

        try (Connection conn = DbUtil.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT 1 FROM Users WHERE username=? AND password=? AND role=N'管理员'")) {
                ps.setString(1, adminUsername);
                ps.setString(2, adminPassword);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        writeJson(resp, java.util.Map.of("ok", false, "message", "管理员账号或密钥错误"));
                        return;
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE Users SET password=? WHERE username=?")) {
                ps.setString(1, newPassword);
                ps.setString(2, username);
                int n = ps.executeUpdate();
                if (n == 0) {
                    writeJson(resp, java.util.Map.of("ok", false, "message", "目标用户不存在"));
                    return;
                }
            }
            writeJson(resp, java.util.Map.of("ok", true));
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            writeJson(resp, java.util.Map.of("ok", false, "message", e.getMessage()));
        }
    }

    private void handleSelfChangePassword(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        LoginUser loginUser = session == null ? null : (LoginUser) session.getAttribute("loginUser");
        if (loginUser == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            writeJson(resp, java.util.Map.of("ok", false, "message", "未登录"));
            return;
        }
        if (!"读者".equals(loginUser.getRole())) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            writeJson(resp, java.util.Map.of("ok", false, "message", "仅读者可在此修改密码"));
            return;
        }

        JsonObject body = JsonUtil.GSON.fromJson(readBody(req), JsonObject.class);
        String oldPassword = body.get("oldPassword").getAsString();
        String newPassword = body.get("newPassword").getAsString();

        if (oldPassword.isEmpty() || newPassword.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            writeJson(resp, java.util.Map.of("ok", false, "message", "请填写完整信息"));
            return;
        }
        if (oldPassword.equals(newPassword)) {
            writeJson(resp, java.util.Map.of("ok", false, "message", "新密码不能与原密码相同"));
            return;
        }

        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE Users SET password=? WHERE username=? AND password=? AND role=N'读者'")) {
            ps.setString(1, newPassword);
            ps.setString(2, loginUser.getUsername());
            ps.setString(3, oldPassword);
            int n = ps.executeUpdate();
            if (n == 0) {
                writeJson(resp, java.util.Map.of("ok", false, "message", "原密码错误"));
                return;
            }
            writeJson(resp, java.util.Map.of("ok", true));
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            writeJson(resp, java.util.Map.of("ok", false, "message", e.getMessage()));
        }
    }
}
