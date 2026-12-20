<%@ page contentType="image/svg+xml;charset=UTF-8" pageEncoding="UTF-8" trimDirectiveWhitespaces="true"
         import="java.security.SecureRandom" %><%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
    response.setHeader("Pragma", "no-cache");

    final String CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    final SecureRandom random = new SecureRandom();
    StringBuilder sb = new StringBuilder(5);
    for (int i = 0; i < 5; i++) {
        sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
    }
    String code = sb.toString();
    session.setAttribute("captchaCode", code);
%><svg xmlns="http://www.w3.org/2000/svg" width="130" height="42" viewBox="0 0 130 42">
<rect width="130" height="42" fill="#fffaf0"/>
<%
    for (int i = 0; i < 6; i++) {
        int x1 = random.nextInt(130), y1 = random.nextInt(42);
        int x2 = random.nextInt(130), y2 = random.nextInt(42);
%>
<line x1="<%= x1 %>" y1="<%= y1 %>" x2="<%= x2 %>" y2="<%= y2 %>" stroke="#d4a574" stroke-opacity="0.5"/>
<%  }
    for (int i = 0; i < code.length(); i++) {
        char ch = code.charAt(i);
        int x = 12 + i * 22;
        int y = 30 + random.nextInt(7) - 3;
        int rotate = random.nextInt(21) - 10;
        int r = 60 + random.nextInt(90), g = 40 + random.nextInt(70), b = 20;
%>
<text x="<%= x %>" y="<%= y %>" fill="rgb(<%= r %>,<%= g %>,<%= b %>)" font-family="Arial,sans-serif" font-size="26" font-weight="bold" transform="rotate(<%= rotate %>,<%= x %>,<%= y %>)"><%= ch %></text>
<%  }
    for (int i = 0; i < 30; i++) {
        int cx = random.nextInt(130), cy = random.nextInt(42);
        int gray = random.nextInt(180);
%>
<circle cx="<%= cx %>" cy="<%= cy %>" r="1" fill="rgb(<%= gray %>,<%= gray %>,<%= gray %>)"/>
<%  } %>
</svg>
