let bookLosses = [];
let currentLossPage = 1;
let lossRecordSearchKeyword = '';
let lossRecordSearchType = 'book-name';
let isAdminUser = false;
let currentReaderLossBorrowId = null;

document.addEventListener('DOMContentLoaded', async function() {
    if (!checkLogin()) {
        return;
    }

    let sessionUser = JSON.parse(sessionStorage.getItem('currentUser'));
    isAdminUser = sessionUser && sessionUser.role === '管理员';

    try {
        await initData();
        await loadBookLosses();
    } catch (e) {
        alert('加载失败：' + e.message);
        return;
    }

    if (isAdminUser) {
        document.getElementById('admin-report-section').style.display = 'block';
        initAdminForm();
    } else {
        document.getElementById('reader-report-section').style.display = 'block';
        renderReaderBorrows();
    }

    renderLossRecords(1);

    document.getElementById('loss-record-search-input').addEventListener('keyup', function(e) {
        if (e.key === 'Enter') {
            searchLossRecords();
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

async function loadBookLosses() {
    bookLosses = await fetchJson('/api/book-losses') || [];
}

function initAdminForm() {
    let bookSelect = document.getElementById('loss-book-select');
    bookSelect.innerHTML = '<option value="">请选择图书</option>';
    books.forEach(function(book) {
        bookSelect.innerHTML += '<option value="' + book.id + '">' + book.name + '（' + (book.book_no || '') + '）</option>';
    });

    let readerSelect = document.getElementById('loss-reader-select');
    readerSelect.innerHTML = '<option value="">请选择责任读者</option>';
    readers.forEach(function(reader) {
        readerSelect.innerHTML += '<option value="' + reader.id + '">' + reader.name + '</option>';
    });

    bookSelect.addEventListener('change', updateAdminBookInfo);
    document.getElementById('loss-type-select').addEventListener('change', updateAdminBookInfo);
    document.getElementById('loss-reason-select').addEventListener('change', updateReaderSelectVisibility);
}

function getActiveBorrowsForBook(bookId) {
    return borrows.filter(function(b) {
        return b.bookId === bookId && b.status !== '已归还' && b.status !== '已损失';
    });
}

function updateAdminBookInfo() {
    let bookId = parseInt(document.getElementById('loss-book-select').value, 10);
    let infoEl = document.getElementById('loss-book-info');
    let borrowSelect = document.getElementById('loss-borrow-select');
    let typeSelect = document.getElementById('loss-type-select');

    if (!bookId) {
        infoEl.textContent = '';
        borrowSelect.style.display = 'none';
        return;
    }

    let book = books.find(function(b) { return b.id === bookId; });
    let activeBorrows = getActiveBorrowsForBook(bookId);
    let stock = book ? book.stock : 0;

    infoEl.textContent = '当前在架库存：' + stock + ' 册，在借：' + activeBorrows.length + ' 册，定价：¥' + formatPrice(book ? book.price : 0);

    let shelfOpt = typeSelect.querySelector('option[value="shelf"]');
    let borrowedOpt = typeSelect.querySelector('option[value="borrowed"]');
    if (shelfOpt) {
        shelfOpt.disabled = stock <= 0;
    }
    if (borrowedOpt) {
        borrowedOpt.disabled = activeBorrows.length === 0;
    }

    let lossType = typeSelect.value;
    if (lossType === 'borrowed') {
        borrowSelect.style.display = '';
        borrowSelect.innerHTML = '<option value="">请选择借阅记录</option>';
        activeBorrows.forEach(function(b) {
            let reader = readers.find(function(r) { return r.id === b.readerId; });
            let readerName = reader ? reader.name : (b.readerName || '未知读者');
            borrowSelect.innerHTML += '<option value="' + b.id + '">' + readerName + '（借阅 ' + b.borrowDate + '）</option>';
        });
    } else {
        borrowSelect.style.display = 'none';
        borrowSelect.value = '';
    }

    updateReaderSelectVisibility();
}

function updateReaderSelectVisibility() {
    let reason = document.getElementById('loss-reason-select').value;
    let lossType = document.getElementById('loss-type-select').value;
    let readerSelect = document.getElementById('loss-reader-select');
    let needReader = (reason === '读者损坏' || reason === '读者遗失') && lossType === 'shelf';
    readerSelect.style.display = needReader ? '' : 'none';
    if (!needReader) {
        readerSelect.value = '';
    }
}

function renderReaderBorrows() {
    let sessionUser = JSON.parse(sessionStorage.getItem('currentUser'));
    let readerId = sessionUser ? sessionUser.readerId : null;
    let tbody = document.getElementById('reader-borrow-table-body');
    let myBorrows = borrows.filter(function(b) {
        return b.readerId === readerId && b.status !== '已归还' && b.status !== '已损失';
    });

    if (myBorrows.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:#999;">暂无在借图书</td></tr>';
        return;
    }

    let html = '';
    myBorrows.forEach(function(borrow) {
        let book = books.find(function(b) { return b.id === borrow.bookId; });
        let bookName = book ? book.name : (borrow.bookName || '未知图书');
        let statusClass = borrow.status === '逾期' ? 'status-overdue' : 'status-borrowing';

        html += '<tr>' +
            '<td>' + bookName + '</td>' +
            '<td>' + borrow.borrowDate + '</td>' +
            '<td>' + borrow.returnDate + '</td>' +
            '<td><span class="status ' + statusClass + '">' + borrow.status + '</span></td>' +
            '<td><button class="btn btn-warning" onclick="openReaderLossModal(' + borrow.id + ', \'' + escapeAttr(bookName) + '\')">上报损失</button></td>' +
            '</tr>';
    });
    tbody.innerHTML = html;
}

function escapeAttr(str) {
    return String(str).replace(/'/g, "\\'").replace(/"/g, '&quot;');
}

function openReaderLossModal(borrowId, bookName) {
    currentReaderLossBorrowId = borrowId;
    document.getElementById('reader-loss-book-name').textContent = '图书：' + bookName;
    document.getElementById('reader-loss-reason').value = '读者损坏';
    document.getElementById('reader-loss-remark').value = '';
    showModal('reader-loss-modal');
}

function submitAdminLoss() {
    let bookId = parseInt(document.getElementById('loss-book-select').value, 10);
    let lossType = document.getElementById('loss-type-select').value;
    let lossReason = document.getElementById('loss-reason-select').value;
    let remark = document.getElementById('loss-remark-input').value.trim();

    if (!bookId) {
        alert('请选择图书');
        return;
    }
    if (!lossType) {
        alert('请选择损失类型');
        return;
    }
    if (!lossReason) {
        alert('请选择损失原因');
        return;
    }

    let body = {
        bookId: bookId,
        lossType: lossType,
        lossReason: lossReason,
        remark: remark || null
    };

    if (lossType === 'borrowed') {
        let borrowId = parseInt(document.getElementById('loss-borrow-select').value, 10);
        if (!borrowId) {
            alert('请选择借阅记录');
            return;
        }
        body.borrowId = borrowId;
    } else if (lossReason === '读者损坏' || lossReason === '读者遗失') {
        let readerId = parseInt(document.getElementById('loss-reader-select').value, 10);
        if (readerId) {
            body.readerId = readerId;
        }
    }

    window.confirmCallback = function() {
        doSubmitLoss(body);
    };
    document.getElementById('confirm-message').textContent = '确定要上报该图书损失吗？此操作不可撤销。';
    document.getElementById('confirm-modal').style.display = 'flex';
}

function submitReaderLoss() {
    if (!currentReaderLossBorrowId) {
        return;
    }

    let lossReason = document.getElementById('reader-loss-reason').value;
    let remark = document.getElementById('reader-loss-remark').value.trim();

    let body = {
        borrowId: currentReaderLossBorrowId,
        lossReason: lossReason,
        remark: remark || null
    };

    window.confirmCallback = function() {
        doSubmitLoss(body);
    };
    document.getElementById('confirm-message').textContent = '确定要上报该图书损失吗？此操作不可撤销。';
    document.getElementById('confirm-modal').style.display = 'flex';
}

async function doSubmitLoss(body) {
    try {
        let res = await fetchJson('/api/book-losses', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });

        if (res && res.ok === false) {
            alert(res.message || '上报失败');
            return;
        }

        closeModal('reader-loss-modal');
        await initData();
        await loadBookLosses();

        if (isAdminUser) {
            updateAdminBookInfo();
        } else {
            renderReaderBorrows();
        }
        renderLossRecords(currentLossPage);

        if (res.needsCompensation) {
            showCompensationModal(res);
        } else {
            alert('图书损失上报成功');
        }
    } catch (e) {
        alert('上报失败：' + e.message);
    }
}

function showCompensationModal(res) {
    let amount = formatPrice(res.compensationAmount);
    let message;
    if (res.isAdmin) {
        let readerPart = res.readerName ? '读者「' + res.readerName + '」' : '相关读者';
        message = '图书「' + res.bookName + '」已上报为「' + res.lossReason + '」。请向' + readerPart + '收取赔偿金额 ¥' + amount + '。';
    } else {
        message = '图书「' + res.bookName + '」已上报为「' + res.lossReason + '」。请向管理员缴纳赔偿金额 ¥' + amount + '。';
    }
    document.getElementById('compensation-message').textContent = message;
    showModal('compensation-modal');
}

function formatPrice(price) {
    let n = parseFloat(price);
    if (isNaN(n)) {
        return '0.00';
    }
    return n.toFixed(2);
}

function renderLossRecords(page) {
    currentLossPage = page;

    let filtered = bookLosses.filter(function(record) {
        let value = '';
        switch (lossRecordSearchType) {
            case 'book-name':
                value = record.bookName || '';
                break;
            case 'reader-name':
                value = record.readerName || '';
                break;
            case 'reason':
                value = record.lossReason || '';
                break;
        }
        return value.toLowerCase().includes(lossRecordSearchKeyword.toLowerCase());
    });

    let totalPages = Math.ceil(filtered.length / 10) || 1;
    let start = (page - 1) * 10;
    let pageData = filtered.slice(start, start + 10);

    let html = '';
    pageData.forEach(function(record) {
        html += '<tr>' +
            '<td>' + (record.bookNo || record.id) + '</td>' +
            '<td>' + (record.bookName || '-') + '</td>' +
            '<td>' + (record.readerName || '-') + '</td>' +
            '<td>' + (record.lossReason || '-') + '</td>' +
            '<td>¥' + formatPrice(record.compensationAmount) + '</td>' +
            '<td>' + (record.reporterName || '-') + '</td>' +
            '<td>' + (record.reportDate || '-') + '</td>' +
            '<td>' + (record.remark || '-') + '</td>' +
            '</tr>';
    });

    if (!html) {
        html = '<tr><td colspan="8" style="text-align:center;color:#999;">暂无损失记录</td></tr>';
    }

    document.getElementById('loss-record-table-body').innerHTML = html;
    renderLossPagination(totalPages, page);
}

function renderLossPagination(totalPages, currentPage) {
    let container = document.getElementById('loss-record-pagination');
    container.innerHTML = '';

    if (totalPages <= 1) {
        return;
    }

    let html = '';
    if (currentPage > 1) {
        html += '<button onclick="renderLossRecords(' + (currentPage - 1) + ')">上一页</button>';
    }
    for (let i = 1; i <= totalPages; i++) {
        if (i === currentPage) {
            html += '<button class="active">' + i + '</button>';
        } else {
            html += '<button onclick="renderLossRecords(' + i + ')">' + i + '</button>';
        }
    }
    if (currentPage < totalPages) {
        html += '<button onclick="renderLossRecords(' + (currentPage + 1) + ')">下一页</button>';
    }
    container.innerHTML = html;
}

function searchLossRecords() {
    lossRecordSearchKeyword = document.getElementById('loss-record-search-input').value;
    lossRecordSearchType = document.getElementById('loss-record-search-type').value;
    renderLossRecords(1);
}
