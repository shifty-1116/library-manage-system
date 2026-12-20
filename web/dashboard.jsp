<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script>window.APP_CONTEXT='<%= request.getContextPath() %>';</script>
    <title>图书借阅管理系统 - 首页导航</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <div class="main-container">
        <div class="sidebar">
            <h2>图书管理系统</h2>
            <ul>
                <li><a href="dashboard.jsp" class="active">首页导航</a></li>
                <li><a href="books.jsp">图书管理</a></li>
                <li><a href="readers.jsp">读者管理</a></li>
                <li><a href="borrow.jsp">借阅记录</a></li>
                <li><a href="categories.jsp">分类管理</a></li>
                <li><a href="book-loss.jsp">图书损失</a></li>
                <li><a href="profile.jsp">个人中心</a></li>
            </ul>
        </div>
        
        <div class="content">
            <div class="content-header">
                <h1>首页导航</h1>
                <div>
                    <span id="current-user">管理员</span>
                    <button class="logout-btn" id="logout-btn">退出登录</button>
                </div>
            </div>
            
            <div class="cards">
                <div class="card">
                    <h3>图书总数</h3>
                    <div class="number" id="total-books">0</div>
                </div>
                <div class="card">
                    <h3>库存总量</h3>
                    <div class="number" id="total-stock">0</div>
                </div>
                <div class="card" id="dashboard-readers-card">
                    <h3>读者人数</h3>
                    <div class="number" id="total-readers">0</div>
                </div>
                <div class="card">
                    <h3>借阅记录</h3>
                    <div class="number" id="total-borrows">0</div>
                </div>
            </div>
            
            <div class="cards">
                <div class="card">
                    <h3>借阅中</h3>
                    <div class="number" style="color: #f39c12;" id="borrowing-count">0</div>
                </div>
                <div class="card">
                    <h3>已归还</h3>
                    <div class="number" style="color: #27ae60;" id="returned-count">0</div>
                </div>
                <div class="card">
                    <h3>逾期数量</h3>
                    <div class="number" style="color: #e74c3c;" id="overdue-count">0</div>
                </div>
                <div class="card">
                    <h3>预警图书</h3>
                    <div class="number" style="color: #e67e22;" id="warning-count">0</div>
                </div>
            </div>
            
            <div class="quick-actions">
                <div class="action-card" onclick="window.location.href='books.jsp'">
                    <div>📚</div>
                    <h4>图书管理</h4>
                </div>
                <div class="action-card" id="dashboard-action-readers" onclick="window.location.href='readers.jsp'">
                    <div>👤</div>
                    <h4>读者管理</h4>
                </div>
                <div class="action-card" onclick="window.location.href='books.jsp'">
                    <div>📖</div>
                    <h4>图书借阅</h4>
                </div>
            </div>
            
            <div style="margin-top: 30px;">
                <h3>图书热门排行</h3>
                <div class="ranking-list" id="ranking-list"></div>
            </div>
        </div>
    </div>
    
    <script src="js/common.js"></script>
    <script src="js/dashboard.js"></script>
</body>
</html>