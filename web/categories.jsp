<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script>window.APP_CONTEXT='<%= request.getContextPath() %>';</script>
    <title>图书借阅管理系统 - 分类管理</title>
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
                <li><a href="borrow.jsp">借阅记录</a></li>
                <li><a href="categories.jsp" class="active">分类管理</a></li>
                <li><a href="book-loss.jsp">图书损失</a></li>
                <li><a href="profile.jsp">个人中心</a></li>
            </ul>
        </div>
        
        <div class="content">
            <div class="content-header">
                <h1>分类管理</h1>
                <div>
                    <span id="current-user">管理员</span>
                    <button class="logout-btn" id="logout-btn">退出登录</button>
                </div>
            </div>
            
            <div class="search-container">
                <input type="text" id="category-search-input" placeholder="请输入分类名称">
                <button class="btn btn-primary" onclick="searchCategories()">搜索</button>
                <button class="btn btn-success" onclick="showAddCategoryModal()">添加分类</button>
            </div>
            
            <table>
                <thead>
                    <tr>
                        <th>分类名称</th>
                        <th>描述</th>
                        <th>图书数量</th>
                        <th>操作</th>
                    </tr>
                </thead>
                <tbody id="categories-table-body"></tbody>
            </table>
        </div>
    </div>
    
    <div class="modal" id="add-category-modal">
        <div class="modal-content">
            <h2>添加分类</h2>
            <input type="hidden" id="category-id">
            <div class="form-group">
                <label>分类名称</label>
                <input type="text" id="category-name" placeholder="请输入分类名称">
            </div>
            <div class="form-group">
                <label>分类描述</label>
                <textarea id="category-desc" placeholder="请输入分类描述"></textarea>
            </div>
            <button class="btn btn-primary" onclick="saveCategory()">保存</button>
            <button class="btn" onclick="closeModal('add-category-modal')">取消</button>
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
    <script src="js/categories.js"></script>
</body>
</html>