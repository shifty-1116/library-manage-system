<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script>window.APP_CONTEXT='<%= request.getContextPath() %>';</script>
    <title>图书借阅管理系统 - 借阅记录</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <div class="main-container">
        <div class="sidebar">
            <h2>图书管理系统</h2>
            <ul>
                <li><a href="dashboard.jsp">首页导航</a></li>
                <li><a href="books.jsp">图书管理</a></li>
                <li><a href="readers.jsp">读者管理</a></li>
                <li><a href="borrow.jsp" class="active">借阅记录</a></li>
                <li><a href="categories.jsp">分类管理</a></li>
                <li><a href="book-loss.jsp">图书损失</a></li>
                <li><a href="profile.jsp">个人中心</a></li>
            </ul>
        </div>
        
        <div class="content">
            <div class="content-header">
                <h1>借阅记录</h1>
                <div>
                    <span id="current-user">管理员</span>
                    <button class="logout-btn" id="logout-btn">退出登录</button>
                </div>
            </div>
            
            <div class="search-container">
                <select id="borrow-search-type">
                    <option value="book-name">图书名称</option>
                    <option value="reader-name">读者姓名</option>
                    <option value="status">借阅状态</option>
                </select>
                <input type="text" id="borrow-search-input" placeholder="状态可填：借阅中 / 已归还 / 逾期 / 已损失">
                <button class="btn btn-primary" onclick="searchBorrows()">搜索</button>
                <button class="btn btn-danger" onclick="batchDeleteBorrows()">批量删除</button>
            </div>
            
            <table>
                <thead>
                    <tr>
                        <th><input type="checkbox" id="select-all-borrows" onclick="toggleSelectAllBorrows()"></th>
                        <th>图书</th>
                        <th>读者</th>
                        <th>借阅日期</th>
                        <th>应还日期</th>
                        <th>归还日期</th>
                        <th>状态</th>
                        <th>备注</th>
                        <th>操作</th>
                    </tr>
                </thead>
                <tbody id="borrow-table-body"></tbody>
            </table>
            
            <div class="pagination" id="borrow-pagination"></div>
        </div>
    </div>
    
    <div class="modal" id="confirm-modal">
        <div class="modal-content">
            <h2>确认操作</h2>
            <p id="confirm-message">确定要执行此操作吗？</p>
            <button class="btn btn-danger" id="confirm-yes">确定</button>
            <button class="btn" id="confirm-no">取消</button>
        </div>
    </div>
    
    <script src="js/common.js"></script>
    <script src="js/borrow.js"></script>
</body>
</html>