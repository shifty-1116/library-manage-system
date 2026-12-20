let currentBorrowPage = 1;
let borrowSearchKeyword = '';
let borrowSearchType = 'book-name';

document.addEventListener('DOMContentLoaded', async function() {
    if (!checkLogin()) {
        return;
    }
    let sessionUser = JSON.parse(sessionStorage.getItem('currentUser'));
    let isAdmin = sessionUser && sessionUser.role === '管理员';
    if (!isAdmin) {
        let batchDel = document.querySelector('.search-container .btn-danger');
        if (batchDel) {
            batchDel.style.display = 'none';
        }
        let selAll = document.getElementById('select-all-borrows');
        if (selAll) {
            selAll.parentElement.style.display = 'none';
        }
        let st = document.getElementById('borrow-search-type');
        if (st) {
            let opt = st.querySelector('option[value="reader-name"]');
            if (opt) {
                opt.remove();
            }
        }
    }
    try {
        await initData();
    } catch (e) {
        alert('加载失败：' + e.message);
        return;
    }

    window.__borrowIsAdmin = isAdmin;
    renderBorrows(1);

    document.getElementById('logout-btn').addEventListener('click', function() {
        logout();
    });

    document.getElementById('borrow-search-input').addEventListener('keyup', function(e) {
        if (e.key === 'Enter') {
            searchBorrows();
        }
    });

    document.getElementById('confirm-yes').addEventListener('click', function() {
        if (window.confirmCallback) {
            window.confirmCallback();
        }
        document.getElementById('confirm-modal').style.display = 'none';
    });

    document.getElementById('confirm-no').addEventListener('click', function() {
        document.getElementById('confirm-modal').style.display = 'none';
    });
});

function renderBorrows(page) {
    currentBorrowPage = page;

    let isAdmin = typeof window.__borrowIsAdmin === 'boolean' ? window.__borrowIsAdmin : true;

    let filtered = borrows.filter(function(borrow) {
        let book = books.find(function(b) {
            return b.id === borrow.bookId;
        });
        let reader = readers.find(function(r) {
            return r.id === borrow.readerId;
        });
        let bookName = book ? book.name : (borrow.bookName || '');
        let readerName = reader ? reader.name : (borrow.readerName || '');

        let value = '';
        switch (borrowSearchType) {
            case 'book-name':
                value = bookName;
                break;
            case 'reader-name':
                value = readerName;
                break;
            case 'status':
                value = borrow.status || '';
                break;
        }
        return value.toLowerCase().includes(borrowSearchKeyword.toLowerCase());
    });

    let totalPages = Math.ceil(filtered.length / 10);
    let start = (page - 1) * 10;
    let end = start + 10;
    let pageData = filtered.slice(start, end);

    let html = '';
    pageData.forEach(function(borrow) {
        let book = books.find(function(b) {
            return b.id === borrow.bookId;
        });
        let reader = readers.find(function(r) {
            return r.id === borrow.readerId;
        });
        let bookName = book ? book.name : (borrow.bookName || '未知图书');
        let readerName = reader ? reader.name : (borrow.readerName || '未知读者');

        let statusClass = 'status-borrowing';
        let statusText = borrow.status || '';
        if (borrow.status === '已归还') {
            statusClass = 'status-returned';
        } else if (borrow.status === '逾期') {
            statusClass = 'status-overdue';
        } else if (borrow.status === '已损失') {
            statusClass = 'status-overdue';
        } else if (borrow.status === '借阅中') {
            statusClass = 'status-borrowing';
        }

        let isOverdue = borrow.status === '逾期';

        html += '<tr' + (isOverdue ? ' style="background-color: #ffebee;"' : '') + '>' +
            (isAdmin ? '<td><input type="checkbox" class="borrow-checkbox" value="' + borrow.id + '"></td>' : '') +
            '<td>' + bookName + '</td>' +
            '<td>' + readerName + '</td>' +
            '<td>' + borrow.borrowDate + '</td>' +
            '<td' + (isOverdue ? ' style="color: #e74c3c; font-weight: bold;"' : '') + '>' + borrow.returnDate + '</td>' +
            '<td>' + (borrow.actualReturnDate || '-') + '</td>' +
            '<td><span class="status ' + statusClass + '">' + statusText + '</span></td>' +
            '<td>' + (borrow.remark || '-') + '</td>' +
            '<td>' +
            (borrow.status !== '已归还' && borrow.status !== '已损失' ? '<button class="btn btn-success" onclick="returnBook(' + borrow.id + ')">归还</button>' : '') +
            (isAdmin ? '<button class="btn btn-danger" onclick="confirmDelete(\'borrow\', ' + borrow.id + ')">删除</button>' : '') +
            '</td>' +
            '</tr>';
    });

    document.getElementById('borrow-table-body').innerHTML = html;
    renderPagination('borrow-pagination', totalPages, page, renderBorrows);
}

function searchBorrows() {
    borrowSearchKeyword = document.getElementById('borrow-search-input').value;
    borrowSearchType = document.getElementById('borrow-search-type').value;
    renderBorrows(1);
}

async function returnBook(id) {
    try {
        let res = await fetchJson('/api/borrow/return?id=' + encodeURIComponent(id), {
            method: 'POST'
        });
        if (res && res.ok === false) {
            alert(res.message || '归还失败');
            return;
        }
        await initData();
        renderBorrows(currentBorrowPage);
        showLocationReminderModal('return', res.location || '');
    } catch (e) {
        alert('归还失败：' + e.message);
    }
}

async function deleteBorrow(id) {
    try {
        await fetchJson('/api/borrows?id=' + encodeURIComponent(id), { method: 'DELETE' });
        await initData();
        renderBorrows(currentBorrowPage);
        alert('删除成功');
    } catch (e) {
        alert('删除失败：' + e.message);
    }
}

async function batchDeleteBorrows() {
    let checkboxes = document.querySelectorAll('.borrow-checkbox:checked');
    if (checkboxes.length === 0) {
        alert('请选择要删除的记录');
        return;
    }

    window.confirmCallback = async function() {
        try {
            for (let i = 0; i < checkboxes.length; i++) {
                let id = parseInt(checkboxes[i].value, 10);
                await fetchJson('/api/borrows?id=' + encodeURIComponent(id), { method: 'DELETE' });
            }
            await initData();
            renderBorrows(currentBorrowPage);
            alert('批量删除成功');
        } catch (e) {
            alert('批量删除失败：' + e.message);
        }
    };

    document.getElementById('confirm-message').textContent = '确定要删除选中的 ' + checkboxes.length + ' 条记录吗？';
    document.getElementById('confirm-modal').style.display = 'flex';
}

function toggleSelectAllBorrows() {
    let checked = document.getElementById('select-all-borrows').checked;
    document.querySelectorAll('.borrow-checkbox').forEach(function(cb) {
        cb.checked = checked;
    });
}

function confirmDelete(type, id) {
    window.confirmCallback = function() {
        switch (type) {
            case 'borrow':
                deleteBorrow(id);
                break;
        }
    };

    document.getElementById('confirm-message').textContent = '确定要删除吗？';
    document.getElementById('confirm-modal').style.display = 'flex';
}

function renderPagination(containerId, totalPages, currentPage, callback) {
    let container = document.getElementById(containerId);
    container.innerHTML = '';

    if (totalPages <= 1) {
        return;
    }

    let html = '<div class="pagination">';

    if (currentPage > 1) {
        html += '<button onclick="' + callback.name + '(' + (currentPage - 1) + ')">上一页</button>';
    }

    for (let i = 1; i <= totalPages; i++) {
        if (i === currentPage) {
            html += '<button class="active">' + i + '</button>';
        } else {
            html += '<button onclick="' + callback.name + '(' + i + ')">' + i + '</button>';
        }
    }

    if (currentPage < totalPages) {
        html += '<button onclick="' + callback.name + '(' + (currentPage + 1) + ')">下一页</button>';
    }

    html += '</div>';
    container.innerHTML = html;
}
