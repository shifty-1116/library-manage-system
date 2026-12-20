<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script>window.APP_CONTEXT='<%= request.getContextPath() %>';</script>
    <title>图书借阅管理系统 - 个人中心</title>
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
                <li><a href="categories.jsp">分类管理</a></li>
                <li><a href="book-loss.jsp">图书损失</a></li>
                <li><a href="profile.jsp" class="active">个人中心</a></li>
            </ul>
        </div>
        
        <div class="content">
            <div class="content-header">
                <h1>个人中心</h1>
                <div>
                    <span id="current-user">管理员</span>
                    <button class="logout-btn" id="logout-btn">退出登录</button>
                </div>
            </div>
            
            <div class="profile-layout">
                <div class="profile-card">
                <h2>个人信息</h2>
                <div class="avatar-section">
                    <div class="avatar-preview large" id="profile-avatar-preview" style="width: 150px; height: 150px; border-radius: 50%; overflow: hidden; position: relative; border: 3px solid #d4a574;">
                        <img id="profile-avatar-img" src="" alt="头像" style="display: none; width: 150px; height: 150px; object-fit: cover; position: absolute; top: 0; left: 0;">
                        <div class="upload-placeholder" id="profile-avatar-placeholder" style="width: 100%; height: 100%; display: flex; justify-content: center; align-items: center; border-radius: 50%;">
                            <span>点击更换头像</span>
                        </div>
                    </div>
                    <input type="file" id="profile-avatar" accept="image/*" style="display: none;">
                    <button class="btn btn-primary" onclick="document.getElementById('profile-avatar').click()" style="margin-top: 10px;">更换头像</button>
                </div>
                <div class="info-row">
                    <div class="info-label">用户名</div>
                    <div class="info-value" id="profile-username">admin</div>
                </div>
                <div class="info-row">
                    <div class="info-label">角色</div>
                    <div class="info-value" id="profile-role">管理员</div>
                </div>
                <div class="info-row">
                    <div class="info-label">登录时间</div>
                    <div class="info-value" id="login-time"></div>
                </div>

                <div id="reader-profile-section" style="display: none; margin-top: 24px; padding-top: 20px; border-top: 1px solid #e8dcc8;">
                    <h3 style="margin-bottom: 12px;">读者档案</h3>
                    <div class="info-row">
                        <div class="info-label">读者编号</div>
                        <div class="info-value" id="profile-reader-no">—</div>
                    </div>
                    <div class="info-row">
                        <div class="info-label">姓名</div>
                        <div class="info-value" id="profile-reader-name">—</div>
                    </div>
                    <div class="info-row">
                        <div class="info-label">电话</div>
                        <div class="info-value" id="profile-reader-phone">—</div>
                    </div>
                    <div class="info-row">
                        <div class="info-label">邮箱</div>
                        <div class="info-value" id="profile-reader-email">—</div>
                    </div>
                    <div class="info-row">
                        <div class="info-label">部门</div>
                        <div class="info-value" id="profile-reader-department">—</div>
                    </div>
                    <div class="info-row">
                        <div class="info-label">地址</div>
                        <div class="info-value" id="profile-reader-address">—</div>
                    </div>
                    <button type="button" class="btn btn-primary" id="reader-edit-contact-btn" style="margin-top: 12px;">编辑联系信息</button>
                    <button type="button" class="btn" id="reader-change-password-btn" style="margin-top: 12px; margin-left: 8px;">更改密码</button>
                </div>
                </div>

                <div class="credit-card" id="credit-card" style="display: none;">
                    <h2>读者信誉</h2>
                    <div class="credit-score-display">
                        <span class="credit-score-value" id="credit-score-value">100</span>
                        <span class="credit-score-help" id="credit-score-help" title="">?</span>
                    </div>
                    <div class="credit-status" id="credit-status-text"></div>
                    <div class="credit-ban-info" id="credit-ban-info" style="display: none;"></div>
                </div>
            </div>
            
            <div style="margin-top: 30px;">
                <h3>我的借阅记录</h3>
                <table>
                    <thead>
                        <tr>
                            <th>图书名称</th>
                            <th>借阅日期</th>
                            <th>应还日期</th>
                            <th>状态</th>
                        </tr>
                    </thead>
                    <tbody id="my-borrows-body"></tbody>
                </table>
            </div>
            
        </div>
    </div>

    <div class="modal" id="profile-reader-contact-modal">
        <div class="modal-content">
            <h2>编辑联系信息</h2>
            <p style="color:#666;font-size:14px;margin-bottom:16px;">可修改电话、邮箱、部门与地址；读者编号与姓名由管理员维护。</p>
            <div class="form-group">
                <label>电话</label>
                <input type="text" id="profile-edit-phone" placeholder="请输入电话">
            </div>
            <div class="form-group">
                <label>邮箱</label>
                <input type="email" id="profile-edit-email" placeholder="请输入邮箱">
            </div>
            <div class="form-group">
                <label>部门</label>
                <input type="text" id="profile-edit-department" placeholder="请输入部门">
            </div>
            <div class="form-group">
                <label>地址</label>
                <input type="text" id="profile-edit-address" placeholder="请输入地址">
            </div>
            <button type="button" class="btn btn-primary" id="profile-save-contact-btn">保存</button>
            <button type="button" class="btn" onclick="closeModal('profile-reader-contact-modal')">取消</button>
        </div>
    </div>

    <div class="modal" id="profile-change-password-modal">
        <div class="modal-content">
            <h2>更改密码</h2>
            <p style="color:#666;font-size:14px;margin-bottom:16px;">请输入原密码以验证身份，然后设置新密码。</p>
            <div class="form-group">
                <label>原密码</label>
                <input type="password" id="profile-old-password" placeholder="请输入原密码" autocomplete="current-password">
            </div>
            <div class="form-group">
                <label>新密码</label>
                <input type="password" id="profile-new-password" placeholder="请输入新密码" autocomplete="new-password">
            </div>
            <div class="form-group">
                <label>确认新密码</label>
                <input type="password" id="profile-confirm-password" placeholder="请再次输入新密码" autocomplete="new-password">
            </div>
            <button type="button" class="btn btn-primary" id="profile-save-password-btn">确认修改</button>
            <button type="button" class="btn" onclick="closeModal('profile-change-password-modal')">取消</button>
        </div>
    </div>
    
    <script src="js/common.js"></script>
    <script src="js/profile.js"></script>
</body>
</html>