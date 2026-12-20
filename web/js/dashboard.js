document.addEventListener('DOMContentLoaded', async function() {
    let user = checkLogin();
    if (!user) {
        return;
    }
    if (user.role !== '管理员') {
        let rc = document.getElementById('dashboard-readers-card');
        if (rc) {
            rc.style.display = 'none';
        }
        let ar = document.getElementById('dashboard-action-readers');
        if (ar) {
            ar.style.display = 'none';
        }
    }
    try {
        await initData();
        let bookRankings = await fetchJson('/api/stats/book-rankings');
        renderDashboardStats();
        renderRanking(bookRankings);
    } catch (e) {
        console.error(e);
        alert('加载数据失败：' + e.message);
        return;
    }

    let logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', function() {
            logout();
        });
    }
});

function renderDashboardStats() {
    document.getElementById('total-books').textContent = String(books.length);

    let totalStock = 0;
    books.forEach(function(b) {
        totalStock += typeof b.stock === 'number' ? b.stock : 0;
    });
    document.getElementById('total-stock').textContent = String(totalStock);

    document.getElementById('total-readers').textContent = String(readers.length);
    document.getElementById('total-borrows').textContent = String(borrows.length);

    let borrowing = 0;
    let returned = 0;
    let overdue = 0;
    borrows.forEach(function(b) {
        if (b.status === '借阅中') {
            borrowing++;
        } else if (b.status === '已归还') {
            returned++;
        } else if (b.status === '逾期') {
            overdue++;
        }
    });
    document.getElementById('borrowing-count').textContent = String(borrowing);
    document.getElementById('returned-count').textContent = String(returned);
    document.getElementById('overdue-count').textContent = String(overdue);

    let warning = 0;
    books.forEach(function(b) {
        let s = typeof b.stock === 'number' ? b.stock : 0;
        if (s > 0 && s < 5) {
            warning++;
        }
    });
    document.getElementById('warning-count').textContent = String(warning);
}

function renderRanking(items) {
    items = Array.isArray(items) ? items : [];

    let el = document.getElementById('ranking-list');
    if (!el) {
        return;
    }

    if (items.length === 0) {
        el.innerHTML = '<p style="color:#666;">暂无借阅统计</p>';
        return;
    }

    let html = '';
    items.forEach(function(row, idx) {
        let name = row.name || ('图书#' + row.bookId);
        let author = row.author || '';
        let cnt = typeof row.count === 'number' ? row.count : parseInt(row.count, 10) || 0;
        let numClass = 'ranking-number' + (idx < 3 ? ' top' : '');
        html += '<div class="ranking-item">' +
            '<div class="' + numClass + '">' + (idx + 1) + '</div>' +
            '<div class="ranking-info">' +
            '<h4>' + name + '</h4>' +
            (author ? '<div class="ranking-author">' + author + '</div>' : '') +
            '<div class="ranking-count">累计借阅 ' + cnt + ' 次</div>' +
            '</div></div>';
    });

    el.innerHTML = html;
}
