<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script>window.APP_CONTEXT='<%= request.getContextPath() %>';</script>
    <title>图书借阅管理系统 - 读者管理</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <div class="main-container">
        <div class="sidebar">
            <h2>图书管理系统</h2>
            <ul>
                <li><a href="dashboard.jsp">首页导航</a></li>
                <li><a href="books.jsp">图书管理</a></li>
                <li><a href="readers.jsp" class="active">读者管理</a></li>
                <li><a href="borrow.jsp">借阅记录</a></li>
                <li><a href="categories.jsp">分类管理</a></li>
                <li><a href="book-loss.jsp">图书损失</a></li>
                <li><a href="profile.jsp">个人中心</a></li>
            </ul>
        </div>
        
        <div class="content">
            <div class="content-header">
                <h1>读者管理</h1>
                <div>
                    <span id="current-user">管理员</span>
                    <button class="logout-btn" id="logout-btn">退出登录</button>
                </div>
            </div>
            
            <div class="search-container">
                <select id="reader-search-type">
                    <option value="id">读者编号</option>
                    <option value="name">姓名</option>
                    <option value="phone">电话</option>
                    <option value="department">部门</option>
                </select>
                <input type="text" id="reader-search-input" placeholder="请输入搜索内容">
                <button class="btn btn-primary" onclick="searchReaders()">搜索</button>
                <button class="btn btn-success" onclick="showAddReaderModal()">添加读者</button>
                <button class="btn btn-danger" onclick="batchDeleteReaders()">批量删除</button>
            </div>
            
            <table>
                <thead>
                    <tr>
                        <th><input type="checkbox" id="select-all-readers" onclick="toggleSelectAllReaders()"></th>
                        <th>编号</th>
                        <th>头像</th>
                        <th>姓名</th>
                        <th>性别</th>
                        <th>电话</th>
                        <th>邮箱</th>
                        <th>部门</th>
                        <th>地址</th>
                        <th>信誉分</th>
                        <th>操作</th>
                    </tr>
                </thead>
                <tbody id="readers-table-body"></tbody>
            </table>
            
            <div class="pagination" id="readers-pagination"></div>
        </div>
    </div>
    
    <div class="modal" id="add-reader-modal">
        <div class="modal-content">
            <h2>添加读者</h2>
            <input type="hidden" id="reader-id">
            <div class="form-group" id="reader-no-group" style="display: none;">
                <label>读者编号</label>
                <input type="text" id="reader-no" readonly placeholder="系统自动生成">
            </div>
            <div class="form-group">
                <label>姓名</label>
                <input type="text" id="reader-name" placeholder="请输入姓名">
            </div>
            <div class="form-group">
                <label>头像图片</label>
                <div class="image-upload-container">
                    <div class="image-preview avatar-preview" id="reader-avatar-preview">
                        <img id="reader-avatar-img" src="" alt="头像预览" style="display: none;">
                        <div class="upload-placeholder" id="reader-avatar-placeholder">
                            <span>点击上传头像</span>
                        </div>
                    </div>
                    <input type="file" id="reader-avatar" accept="image/*" style="display: none;">
                    <button class="btn btn-primary" onclick="document.getElementById('reader-avatar').click()">选择图片</button>
                    <button class="btn btn-danger" onclick="clearReaderAvatar()" style="display: none;" id="clear-reader-avatar-btn">清除图片</button>
                </div>
            </div>
            <div class="form-group">
                <label>性别</label>
                <select id="reader-gender">
                    <option value="男">男</option>
                    <option value="女">女</option>
                </select>
            </div>
            <div class="form-group">
                <label>电话</label>
                <input type="text" id="reader-phone" placeholder="请输入电话">
            </div>
            <div class="form-group">
                <label>邮箱</label>
                <input type="email" id="reader-email" placeholder="请输入邮箱">
            </div>
            <div class="form-group">
                <label>部门</label>
                <input type="text" id="reader-department" placeholder="请输入部门">
            </div>
            <div class="form-group">
                <label>地址</label>
                <input type="text" id="reader-address" placeholder="请输入地址">
            </div>
            <div class="form-group" id="reader-credit-group" style="display: none;">
                <label>信誉分</label>
                <input type="number" id="reader-credit-score" min="0" max="100" placeholder="0-100">
                <p style="color:#666;font-size:13px;margin-top:6px;">修改信誉分仅管理员可用；降低分数可能触发借书限制。</p>
            </div>
            <button class="btn btn-primary" onclick="saveReader()">保存</button>
            <button class="btn" onclick="closeModal('add-reader-modal')">取消</button>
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
    <script src="js/readers.js"></script>
</body>
</html>