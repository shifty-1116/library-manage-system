<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script>window.APP_CONTEXT='<%= request.getContextPath() %>';</script>
    <title>图书借阅管理系统 - 登录</title>
    <link rel="stylesheet" href="css/style.css">
</head>
<body>
    <div class="login-container">
        <div class="login-box">
            <h1>图书借阅管理系统</h1>
            <div class="error-message" id="login-error">账号或密码错误</div>
            <div class="form-group">
                <label for="username">用户名</label>
                <input type="text" id="username" placeholder="请输入用户名" autocomplete="username">
            </div>
            <div class="form-group">
                <label for="password">密码</label>
                <input type="password" id="password" placeholder="请输入密码" autocomplete="current-password">
            </div>
            <div class="form-group">
                <label for="captcha">验证码</label>
                <div class="captcha-group">
                    <input type="text" id="captcha" placeholder="请输入验证码" maxlength="5" autocomplete="off">
                    <img id="captcha-img" src="<%= request.getContextPath() %>/captcha.jsp" alt="验证码" title="点击刷新验证码">
                </div>
            </div>
            <button id="login-btn">登录</button>
            <div class="login-links">
                <button class="link-btn" onclick="showRegisterModal()">注册账号</button>
                <button class="link-btn" onclick="showForgotPasswordModal()">忘记密码</button>
            </div>
        </div>
        
        <!-- 注册弹窗 -->
        <div class="modal" id="register-modal">
            <div class="modal-content">
                <h2>注册账号</h2>
                <div class="form-group">
                    <label>用户名</label>
                    <input type="text" id="register-username" placeholder="请输入用户名">
                </div>
                <div class="form-group">
                    <label>密码</label>
                    <input type="password" id="register-password" placeholder="请输入密码">
                </div>
                <div class="form-group">
                    <label>确认密码</label>
                    <input type="password" id="register-confirm" placeholder="请再次输入密码">
                </div>
                <button class="btn btn-primary" onclick="register()">注册</button>
                <button class="btn" onclick="closeModal('register-modal')">取消</button>
            </div>
        </div>
        
        <!-- 修改密码弹窗 -->
        <div class="modal" id="forgot-modal">
            <div class="modal-content">
                <h2>修改密码</h2>
                <p style="color:#666;font-size:14px;margin-bottom:16px;">需验证任一管理员账号密钥后方可重置用户密码</p>
                <div class="form-group">
                    <label>管理员账号</label>
                    <input type="text" id="forgot-admin-username" placeholder="请输入管理员账号">
                </div>
                <div class="form-group">
                    <label>管理员密钥</label>
                    <input type="password" id="forgot-admin-password" placeholder="请输入管理员密钥">
                </div>
                <div class="form-group">
                    <label>目标用户名</label>
                    <input type="text" id="forgot-username" placeholder="请输入要修改密码的用户名">
                </div>
                <div class="form-group">
                    <label>新密码</label>
                    <input type="password" id="forgot-new-password" placeholder="请输入新密码">
                </div>
                <div class="form-group">
                    <label>确认密码</label>
                    <input type="password" id="forgot-confirm" placeholder="请再次输入新密码">
                </div>
                <button class="btn btn-primary" onclick="forgotPassword()">确认修改</button>
                <button class="btn" onclick="closeModal('forgot-modal')">取消</button>
            </div>
        </div>
    </div>
    
    <script src="js/common.js"></script>
    <script src="js/login.js"></script>
</body>
</html>