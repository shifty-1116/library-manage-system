<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <script>window.APP_CONTEXT='<%= request.getContextPath() %>';</script>
    <title>图书借阅管理系统 - 图书损失</title>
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
                <li><a href="book-loss.jsp" class="active">图书损失</a></li>
                <li><a href="profile.jsp">个人中心</a></li>
            </ul>
        </div>

        <div class="content">
            <div class="content-header">
                <h1>图书损失</h1>
                <div>
                    <span id="current-user">管理员</span>
                    <button class="logout-btn" id="logout-btn">退出登录</button>
                </div>
            </div>

            <div id="admin-report-section" style="display:none;">
                <h2 style="margin-bottom: 15px; color: #5d4037;">上报图书损失</h2>
                <div class="search-container" style="flex-wrap: wrap; gap: 10px;">
                    <select id="loss-book-select" style="min-width: 220px;">
                        <option value="">请选择图书</option>
                    </select>
                    <select id="loss-type-select" style="min-width: 160px;">
                        <option value="">请选择损失类型</option>
                        <option value="shelf">在架图书损失</option>
                        <option value="borrowed">在借图书损失</option>
                    </select>
                    <select id="loss-borrow-select" style="min-width: 220px; display:none;">
                        <option value="">请选择借阅记录</option>
                    </select>
                    <select id="loss-reason-select" style="min-width: 160px;">
                        <option value="">请选择损失原因</option>
                        <option value="自然损坏">自然损坏</option>
                        <option value="读者损坏">读者损坏</option>
                        <option value="馆内遗失">馆内遗失</option>
                        <option value="读者遗失">读者遗失</option>
                    </select>
                    <select id="loss-reader-select" style="min-width: 160px; display:none;">
                        <option value="">请选择责任读者</option>
                    </select>
                    <input type="text" id="loss-remark-input" placeholder="备注（可选）" style="min-width: 180px;">
                    <button class="btn btn-warning" onclick="submitAdminLoss()">确认上报</button>
                </div>
                <p id="loss-book-info" style="margin: 10px 0; color: #666;"></p>
            </div>

            <div id="reader-report-section" style="display:none;">
                <h2 style="margin-bottom: 15px; color: #5d4037;">我的在借图书 - 上报损失</h2>
                <table>
                    <thead>
                        <tr>
                            <th>图书</th>
                            <th>借阅日期</th>
                            <th>应还日期</th>
                            <th>状态</th>
                            <th>操作</th>
                        </tr>
                    </thead>
                    <tbody id="reader-borrow-table-body"></tbody>
                </table>
            </div>

            <hr style="margin: 30px 0; border: none; border-top: 1px solid #ddd;">

            <h2 style="margin-bottom: 15px; color: #5d4037;">损失记录</h2>
            <div class="search-container">
                <select id="loss-record-search-type">
                    <option value="book-name">图书名称</option>
                    <option value="reader-name">读者姓名</option>
                    <option value="reason">损失原因</option>
                </select>
                <input type="text" id="loss-record-search-input" placeholder="请输入搜索内容">
                <button class="btn btn-primary" onclick="searchLossRecords()">搜索</button>
            </div>

            <table>
                <thead>
                    <tr>
                        <th>编号</th>
                        <th>图书</th>
                        <th>读者</th>
                        <th>损失原因</th>
                        <th>赔偿金额</th>
                        <th>上报人</th>
                        <th>上报时间</th>
                        <th>备注</th>
                    </tr>
                </thead>
                <tbody id="loss-record-table-body"></tbody>
            </table>
            <div class="pagination" id="loss-record-pagination"></div>
        </div>
    </div>

    <div class="modal" id="reader-loss-modal">
        <div class="modal-content">
            <h2>上报图书损失</h2>
            <p id="reader-loss-book-name" style="margin-bottom: 15px;"></p>
            <div class="form-group">
                <label>损失原因</label>
                <select id="reader-loss-reason">
                    <option value="读者损坏">读者损坏</option>
                    <option value="读者遗失">读者遗失</option>
                </select>
            </div>
            <div class="form-group">
                <label>备注（可选）</label>
                <input type="text" id="reader-loss-remark" placeholder="请输入备注">
            </div>
            <button class="btn btn-warning" onclick="submitReaderLoss()">确认上报</button>
            <button class="btn" onclick="closeModal('reader-loss-modal')">取消</button>
        </div>
    </div>

    <div class="modal" id="compensation-modal">
        <div class="modal-content location-reminder-content">
            <h2>赔偿提醒</h2>
            <p id="compensation-message" class="location-reminder-message"></p>
            <button type="button" class="btn btn-primary" onclick="closeModal('compensation-modal')">我知道了</button>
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
    <script src="js/book-loss.js"></script>
</body>
</html>
