package org.example.library.util;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 读者信誉分：初始 100；逾期 -5；按时归还 +3；降级触发借书限制（仅向下跨阈值时生效，加分不重新处罚）。
 */
public final class CreditService {

    public static final int INITIAL_SCORE = 100;
    public static final int OVERDUE_PENALTY = 5;
    public static final int ON_TIME_BONUS = 3;
    public static final int WARNING_THRESHOLD = 90;

    private CreditService() {
    }

    public static Map<String, Object> getCreditInfo(Connection conn, int readerId) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT credit_score, borrow_ban_until FROM Readers WHERE id=?")) {
            ps.setInt(1, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Map.of();
                }
                int score = rs.getInt("credit_score");
                Date banUntil = rs.getDate("borrow_ban_until");
                LocalDate banDate = banUntil == null ? null : banUntil.toLocalDate();
                LocalDate today = LocalDate.now();
                boolean banned = banDate != null && banDate.isAfter(today);
                Map<String, Object> info = new LinkedHashMap<>();
                info.put("creditScore", score);
                info.put("borrowBanUntil", banDate == null ? null : banDate.toString());
                info.put("borrowBanned", banned);
                info.put("showCreditWarning", score <= WARNING_THRESHOLD);
                return info;
            }
        }
    }

    public static void checkBorrowAllowed(Connection conn, int readerId) throws Exception {
        Map<String, Object> info = getCreditInfo(conn, readerId);
        if (Boolean.TRUE.equals(info.get("borrowBanned"))) {
            throw new IllegalArgumentException(
                    "信誉分过低，借书受限至 " + info.get("borrowBanUntil") + "，到期后可继续借书");
        }
    }

    public static void applyOverduePenalty(Connection conn, int borrowId, int readerId) throws Exception {
        try (PreparedStatement chk = conn.prepareStatement(
                "SELECT credit_penalty_applied FROM Borrows WHERE id=?")) {
            chk.setInt(1, borrowId);
            try (ResultSet rs = chk.executeQuery()) {
                if (!rs.next() || rs.getBoolean("credit_penalty_applied")) {
                    return;
                }
            }
        }

        int oldScore = readScore(conn, readerId);
        int newScore = Math.max(0, oldScore - OVERDUE_PENALTY);
        LocalDate today = LocalDate.now();
        LocalDate newBanUntil = computeBanOnScoreDrop(oldScore, newScore, today, readBanUntil(conn, readerId));

        try (PreparedStatement up = conn.prepareStatement(
                """
                        UPDATE Readers SET credit_score=?, borrow_ban_until=?
                        WHERE id=?
                        """)) {
            up.setInt(1, newScore);
            if (newBanUntil == null) {
                up.setNull(2, java.sql.Types.DATE);
            } else {
                up.setDate(2, Date.valueOf(newBanUntil));
            }
            up.setInt(3, readerId);
            up.executeUpdate();
        }

        try (PreparedStatement mark = conn.prepareStatement(
                "UPDATE Borrows SET credit_penalty_applied=1 WHERE id=?")) {
            mark.setInt(1, borrowId);
            mark.executeUpdate();
        }
    }

    public static void applyOnTimeReturnBonus(Connection conn, int readerId,
                                                LocalDate dueDate, LocalDate actualReturnDate) throws Exception {
        if (dueDate == null || actualReturnDate == null || actualReturnDate.isAfter(dueDate)) {
            return;
        }
        int oldScore = readScore(conn, readerId);
        int newScore = Math.min(INITIAL_SCORE, oldScore + ON_TIME_BONUS);
        if (newScore == oldScore) {
            return;
        }
        try (PreparedStatement up = conn.prepareStatement(
                "UPDATE Readers SET credit_score=? WHERE id=?")) {
            up.setInt(1, newScore);
            up.setInt(2, readerId);
            up.executeUpdate();
        }
    }

    /**
     * 管理员修改信誉分：仅当分数下降时可能触发借书限制，分数上升不触发处罚、不缩短已有禁借期。
     */
    public static void applyAdminScoreChange(Connection conn, int readerId, int newScore) throws Exception {
        newScore = Math.max(0, Math.min(INITIAL_SCORE, newScore));
        int oldScore = readScore(conn, readerId);
        LocalDate today = LocalDate.now();
        LocalDate existingBan = readBanUntil(conn, readerId);
        LocalDate newBanUntil = existingBan;
        if (newScore < oldScore) {
            newBanUntil = computeBanOnScoreDrop(oldScore, newScore, today, existingBan);
        }
        try (PreparedStatement up = conn.prepareStatement(
                """
                        UPDATE Readers SET credit_score=?, borrow_ban_until=?
                        WHERE id=?
                        """)) {
            up.setInt(1, newScore);
            if (newBanUntil == null) {
                up.setNull(2, java.sql.Types.DATE);
            } else {
                up.setDate(2, Date.valueOf(newBanUntil));
            }
            up.setInt(3, readerId);
            up.executeUpdate();
        }
    }

    static LocalDate computeBanOnScoreDrop(int oldScore, int newScore, LocalDate today, LocalDate existingBan) {
        if (newScore >= oldScore) {
            return existingBan;
        }
        LocalDate candidate = existingBan;
        if (oldScore > 60 && newScore <= 60) {
            candidate = maxDate(candidate, today.plusDays(30));
        } else if (oldScore > 70 && newScore <= 70) {
            candidate = maxDate(candidate, today.plusDays(7));
        } else if (oldScore > 85 && newScore <= 85) {
            candidate = maxDate(candidate, today.plusDays(3));
        }
        return candidate;
    }

    private static LocalDate maxDate(LocalDate a, LocalDate b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.isAfter(b) ? a : b;
    }

    private static int readScore(Connection conn, int readerId) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT credit_score FROM Readers WHERE id=?")) {
            ps.setInt(1, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return INITIAL_SCORE;
                }
                return rs.getInt("credit_score");
            }
        }
    }

    private static LocalDate readBanUntil(Connection conn, int readerId) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT borrow_ban_until FROM Readers WHERE id=?")) {
            ps.setInt(1, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Date d = rs.getDate("borrow_ban_until");
                return d == null ? null : d.toLocalDate();
            }
        }
    }
}
