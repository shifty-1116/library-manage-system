<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script>window.APP_CONTEXT='<%= request.getContextPath() %>';</script>
    <title>图书借阅管理系统 - 图书管理</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <div class="main-container">
        <div class="sidebar">
            <h2>图书管理系统</h2>
            <ul>
                <li><a href="dashboard.jsp">首页导航</a></li>
                <li><a href="books.jsp" class="active">图书管理</a></li>
                <li><a href="readers.jsp">读者管理</a></li>
                <li><a href="borrow.jsp">借阅记录</a></li>
                <li><a href="categories.jsp">分类管理</a></li>
                <li><a href="book-loss.jsp">图书损失</a></li>
                <li><a href="profile.jsp">个人中心</a></li>
            </ul>
        </div>
        
        <div class="content">
            <div class="content-header">
                <h1>图书管理</h1>
                <div>
                    <span id="current-user">管理员</span>
                    <button class="logout-btn" id="logout-btn">退出登录</button>
                </div>
            </div>
            
            <div class="search-container">
                <select id="book-search-type">
                    <option value="id">图书编号</option>
                    <option value="name">书名</option>
                    <option value="author">作者</option>
                    <option value="category">分类</option>
                    <option value="location">馆藏位置</option>
                </select>
                <input type="text" id="book-search-input" placeholder="请输入搜索内容">
                <button class="btn btn-primary" onclick="searchBooks()">搜索</button>
                <button class="btn btn-success" onclick="showAddBookModal()">添加图书</button>
                <button class="btn btn-danger" onclick="batchDeleteBooks()">批量删除</button>
            </div>
            
            <table>
                <thead>
                    <tr>
                        <th><input type="checkbox" id="select-all-books" onclick="toggleSelectAllBooks()"></th>
                        <th>编号</th>
                        <th>书名</th>
                        <th>作者</th>
                        <th>出版社</th>
                        <th>分类</th>
                        <th>馆藏位置</th>
                        <th>价格</th>
                        <th>库存</th>
                        <th>状态</th>
                        <th>操作</th>
                    </tr>
                </thead>
                <tbody id="books-table-body"></tbody>
            </table>
            
            <div class="pagination" id="books-pagination"></div>
        </div>
    </div>
    
    <div class="modal" id="add-book-modal">
        <div class="modal-content">
            <h2>添加图书</h2>
            <input type="hidden" id="book-id">
            <div class="form-group" id="book-no-group" style="display: none;">
                <label>图书编号</label>
                <input type="text" id="book-no" readonly placeholder="系统自动生成">
            </div>
            <div class="form-group">
                <label>书名</label>
                <input type="text" id="book-name" placeholder="请输入书名">
            </div>
            <div class="form-group">
                <label>封面图片</label>
                <div class="image-upload-container">
                    <div class="image-preview" id="book-cover-preview">
                        <img id="book-cover-img" src="" alt="封面预览" style="display: none;">
                        <div class="upload-placeholder" id="book-cover-placeholder">
                            <span>点击上传封面</span>
                        </div>
                    </div>
                    <input type="file" id="book-cover" accept="image/*" style="display: none;">
                    <button class="btn btn-primary" onclick="document.getElementById('book-cover').click()">选择图片</button>
                    <button class="btn btn-danger" onclick="clearBookCover()" style="display: none;" id="clear-book-cover-btn">清除图片</button>
                </div>
            </div>
            <div class="form-group">
                <label>作者</label>
                <input type="text" id="book-author" placeholder="请输入作者">
            </div>
            <div class="form-group">
                <label>出版社</label>
                <input type="text" id="book-publisher" placeholder="请输入出版社">
            </div>
            <div class="form-group">
                <label>出版日期</label>
                <input type="date" id="book-date">
            </div>
            <div class="form-group">
                <label>价格</label>
                <input type="number" id="book-price" placeholder="请输入价格">
            </div>
            <div class="form-group">
                <label>分类</label>
                <select id="book-category"></select>
            </div>
            <div class="form-group">
                <label>馆藏位置</label>
                <input type="text" id="book-location" placeholder="如：第一书架第一排">
            </div>
            <div class="form-group">
                <label>库存</label>
                <input type="number" id="book-stock" placeholder="请输入库存数量">
            </div>
            <div class="form-group">
                <label>简介</label>
                <textarea id="book-desc" placeholder="请输入图书简介"></textarea>
            </div>
            <button class="btn btn-primary" onclick="saveBook()">保存</button>
            <button class="btn" onclick="closeModal('add-book-modal')">取消</button>
        </div>
    </div>
    
    <div class="modal" id="borrow-modal">
        <div class="modal-content">
            <h2>借阅图书</h2>
            <input type="hidden" id="borrow-id">
            <div class="form-group">
                <label>选择图书</label>
                <select id="borrow-book" onchange="updateBorrowBookLocation()"></select>
            </div>
            <div class="form-group" id="borrow-location-group">
                <label>馆藏位置</label>
                <div id="borrow-book-location" class="location-badge">—</div>
            </div>
            <div class="form-group" id="borrow-reader-group">
                <label>选择读者</label>
                <select id="borrow-reader"></select>
            </div>
            <div class="form-group">
                <label>借阅日期</label>
                <input type="date" id="borrow-date" value="">
            </div>
            <div class="form-group">
                <label>应还日期</label>
                <input type="date" id="return-date" value="">
            </div>
            <div class="form-group">
                <label>备注</label>
                <textarea id="borrow-remark" placeholder="请输入备注信息"></textarea>
            </div>
            <button type="button" class="btn btn-primary" onclick="saveBorrow()">确认借阅</button>
            <button type="button" class="btn" onclick="closeModal('borrow-modal')">取消</button>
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
    <script src="js/borrow-modal.js"></script>
    <script src="js/books.js"></script>
</body>
</html>