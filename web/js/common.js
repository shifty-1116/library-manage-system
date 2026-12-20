let books = [];
let readers = [];
let borrows = [];
let categories = [];

const USE_SERVER_API = true;

/**
 * 将站内路径拼上 Servlet 上下文路径（由 JSP 注入 window.APP_CONTEXT）。
 * 部署在子路径（如 /webproject_Web_exploded）时避免请求误发到 http://host:port/api/... 导致 404。
 */
function resolveApiUrl(path) {
    if (!path) {
        return path;
    }
    if (/^https?:\/\//i.test(path)) {
        return path;
    }
    var ctx = typeof window.APP_CONTEXT === 'string' ? window.APP_CONTEXT : '';
    if (path.charAt(0) !== '/') {
        path = '/' + path;
    }
    return ctx + path;
}

async function fetchJson(url, options) {
    const opts = Object.assign({ credentials: 'same-origin' }, options || {});
    const res = await fetch(resolveApiUrl(url), opts);
    if (res.status === 401) {
        sessionStorage.removeItem('currentUser');
        window.location.href = 'index.jsp';
        throw new Error('未登录');
    }
    const text = await res.text();
    if (!res.ok) {
        let msg = text || res.statusText;
        try {
            const j = JSON.parse(text);
            if (j && j.message) {
                msg = j.message;
            }
        } catch (ignore) {
        }
        throw new Error(msg);
    }
    if (!text) {
        return null;
    }
    return JSON.parse(text);
}

async function initData() {
    if (!USE_SERVER_API) {
        books = JSON.parse(localStorage.getItem('books') || '[]');
        readers = JSON.parse(localStorage.getItem('readers') || '[]');
        borrows = JSON.parse(localStorage.getItem('borrows') || '[]');
        categories = JSON.parse(localStorage.getItem('categories') || '[]');
        return;
    }
    const [c, b, r, br] = await Promise.all([
        fetchJson('/api/categories'),
        fetchJson('/api/books'),
        fetchJson('/api/readers'),
        fetchJson('/api/borrows')
    ]);
    categories = c || [];
    books = b || [];
    readers = r || [];
    borrows = br || [];
}

function saveData() {
    if (!USE_SERVER_API) {
        try {
            localStorage.setItem('books', JSON.stringify(books));
            localStorage.setItem('readers', JSON.stringify(readers));
            localStorage.setItem('borrows', JSON.stringify(borrows));
            localStorage.setItem('categories', JSON.stringify(categories));
        } catch (e) {
            console.error('保存数据失败:', e);
            alert('保存数据失败: ' + e.message);
        }
    }
}

function checkLogin() {
    let user = sessionStorage.getItem('currentUser');
    if (!user) {
        window.location.href = 'index.jsp';
        return null;
    }
    return JSON.parse(user);
}

function initSidebar() {
    if (!document.querySelector('.sidebar')) {
        return;
    }
    let user = checkLogin();
    if (!user) {
        return;
    }

    let currentUserEl = document.getElementById('current-user');
    if (currentUserEl) {
        currentUserEl.textContent = user.username + ' (' + user.role + ')';
    }

    if (user.role === '读者') {
        let sidebarLinks = document.querySelectorAll('.sidebar ul li a');
        sidebarLinks.forEach(link => {
            let href = link.getAttribute('href');
            if (href === 'readers.jsp' || href === 'categories.jsp') {
                link.parentElement.style.display = 'none';
            }
        });
    }
}

async function logout() {
    try {
        await fetch(resolveApiUrl('/api/logout'), { method: 'POST', credentials: 'same-origin' });
    } catch (e) {
        console.warn(e);
    }
    sessionStorage.removeItem('currentUser');
    window.location.href = 'index.jsp';
}

function closeModal(modalId) {
    let modal = document.getElementById(modalId);
    if (modal) {
        modal.style.display = 'none';
    }
}

function showModal(modalId) {
    let modal = document.getElementById(modalId);
    if (modal) {
        modal.style.display = 'flex';
    }
}

function showCreditWarningModal(info) {
    if (!info) {
        return;
    }
    let score = info.creditScore != null ? info.creditScore : '—';
    let banText = '';
    if (info.borrowBanned && info.borrowBanUntil) {
        banText = '<p style="color:#856404;margin-top:12px;">当前借书受限，解禁日期：' + info.borrowBanUntil + '</p>';
    }
    let modal = document.getElementById('credit-warning-modal');
    if (!modal) {
        modal = document.createElement('div');
        modal.id = 'credit-warning-modal';
        modal.className = 'modal';
        modal.innerHTML =
            '<div class="modal-content">' +
            '<h2>信誉分提醒</h2>' +
            '<div class="credit-warning-body"></div>' +
            '<button type="button" class="btn btn-primary" onclick="closeModal(\'credit-warning-modal\')">我知道了</button>' +
            '</div>';
        document.body.appendChild(modal);
    }
    modal.querySelector('.credit-warning-body').innerHTML =
        '<p>您的当前信誉分为 <strong style="color:#e67e22;">' + score + '</strong> 分，已低于 90 分。</p>' +
        '<p style="color:#666;font-size:14px;margin-top:10px;">请按时归还图书以恢复信誉。逾期将扣分并可能限制借书。</p>' +
        banText;
    showModal('credit-warning-modal');
}

function checkPendingCreditWarning() {
    let raw = sessionStorage.getItem('creditWarning');
    if (!raw) {
        return;
    }
    sessionStorage.removeItem('creditWarning');
    try {
        showCreditWarningModal(JSON.parse(raw));
    } catch (e) {
        console.warn(e);
    }
}

function showLocationReminderModal(type, location) {
    let locText = location || '未设置馆藏位置';
    let message = type === 'borrow'
        ? '借阅成功！请前往（' + locText + '）取书！'
        : '归还成功！请将图书归还至（' + locText + '）！';

    let modal = document.getElementById('location-reminder-modal');
    if (!modal) {
        modal = document.createElement('div');
        modal.id = 'location-reminder-modal';
        modal.className = 'modal';
        modal.innerHTML =
            '<div class="modal-content location-reminder-content">' +
            '<p class="location-reminder-message"></p>' +
            '<button type="button" class="btn btn-primary" onclick="closeModal(\'location-reminder-modal\')">我知道了</button>' +
            '</div>';
        document.body.appendChild(modal);
    }

    modal.querySelector('.location-reminder-message').textContent = message;
    showModal('location-reminder-modal');
}

function compressImage(file, maxSizeKB) {
    return new Promise(function(resolve, reject) {
        let reader = new FileReader();
        reader.onload = function(e) {
            let img = new Image();
            img.onload = function() {
                let canvas = document.createElement('canvas');
                let ctx = canvas.getContext('2d');

                let maxSize = maxSizeKB * 1024;
                let quality = 0.9;
                let dataUrl = e.target.result;

                if (dataUrl.length <= maxSize) {
                    resolve(dataUrl);
                    return;
                }

                while (dataUrl.length > maxSize && quality > 0.1) {
                    let ratio = Math.sqrt(maxSize / dataUrl.length);
                    let newWidth = Math.max(100, img.width * ratio);
                    let newHeight = Math.max(100, img.height * ratio);

                    canvas.width = newWidth;
                    canvas.height = newHeight;
                    ctx.drawImage(img, 0, 0, newWidth, newHeight);

                    dataUrl = canvas.toDataURL('image/jpeg', quality);
                    quality -= 0.1;
                }

                resolve(dataUrl);
            };
            img.onerror = function() {
                reject(new Error('图片加载失败'));
            };
            img.src = e.target.result;
        };
        reader.onerror = function() {
            reject(new Error('文件读取失败'));
        };
        reader.readAsDataURL(file);
    });
}

function confirmDelete(type, id) {
    window.confirmCallback = function() {
        switch (type) {
            case 'book':
                if (typeof deleteBook === 'function') {
                    deleteBook(id);
                }
                break;
            case 'reader':
                if (typeof deleteReader === 'function') {
                    deleteReader(id);
                }
                break;
            case 'borrow':
                if (typeof deleteBorrow === 'function') {
                    deleteBorrow(id);
                }
                break;
            case 'category':
                if (typeof deleteCategory === 'function') {
                    deleteCategory(id);
                }
                break;
        }
    };

    document.getElementById('confirm-message').textContent = '确定要删除吗？';
    document.getElementById('confirm-modal').style.display = 'flex';
}

function resetAllData() {
    if (USE_SERVER_API) {
        alert('已连接数据库，无法在此重置演示数据。');
        return;
    }
    if (confirm('确定要重置所有数据吗？这将清除所有自定义数据！')) {
        localStorage.clear();
        sessionStorage.clear();
        alert('数据已重置！请重新登录。');
        window.location.href = 'index.jsp';
    }
}

document.addEventListener('DOMContentLoaded', function() {
    let logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', function() {
            logout();
        });
    }

    initSidebar();
    checkPendingCreditWarning();
});
