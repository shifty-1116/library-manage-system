/**
 * 图书借阅弹层（图书管理页与管理员在借阅页的归还等逻辑共用数据源 books/readers）
 * 依赖：common.js（initData、fetchJson、closeModal）、页面已存在 #borrow-modal 内表单元素
 */

function fillBorrowBookSelect() {
    let select = document.getElementById('borrow-book');
    if (!select) {
        return;
    }
    select.innerHTML = '';
    let availableBooks = books.filter(function(b) {
        return b.stock > 0;
    });
    availableBooks.forEach(function(book) {
        let option = document.createElement('option');
        option.value = book.id;
        option.textContent = book.name + ' (' + book.book_no + ')';
        option.dataset.location = book.location || '';
        select.appendChild(option);
    });
}

function fillBorrowReaderSelect() {
    let select = document.getElementById('borrow-reader');
    if (!select) {
        return;
    }
    select.innerHTML = '';
    readers.forEach(function(reader) {
        let option = document.createElement('option');
        option.value = reader.id;
        option.textContent = reader.name + ' (' + reader.reader_no + ')';
        select.appendChild(option);
    });
}

function showBorrowModal(preBookId) {
    let modal = document.getElementById('borrow-modal');
    if (!modal) {
        return;
    }

    let hid = document.getElementById('borrow-id');
    if (hid) {
        hid.value = '';
    }
    document.getElementById('borrow-remark').value = '';
    fillBorrowBookSelect();

    let sessionUser = JSON.parse(sessionStorage.getItem('currentUser') || '{}');
    let isAdmin = sessionUser.role === '管理员';
    let grp = document.getElementById('borrow-reader-group');
    if (isAdmin) {
        if (grp) {
            grp.style.display = '';
        }
        fillBorrowReaderSelect();
    } else {
        if (grp) {
            grp.style.display = 'none';
        }
        let sel = document.getElementById('borrow-reader');
        sel.innerHTML = '';
        if (sessionUser.readerId != null) {
            let opt = document.createElement('option');
            opt.value = String(sessionUser.readerId);
            opt.textContent = sessionUser.username;
            sel.appendChild(opt);
        }
    }

    if (preBookId != null && preBookId !== '') {
        let bookSel = document.getElementById('borrow-book');
        let opt = bookSel.querySelector('option[value="' + String(preBookId) + '"]');
        if (opt) {
            bookSel.value = String(preBookId);
        }
    }

    let today = new Date();
    let todayStr = today.toISOString().split('T')[0];
    let nextWeek = new Date(today);
    nextWeek.setDate(nextWeek.getDate() + 7);
    let nextWeekStr = nextWeek.toISOString().split('T')[0];
    document.getElementById('borrow-date').value = todayStr;
    document.getElementById('return-date').value = nextWeekStr;

    modal.style.display = 'flex';
    updateBorrowBookLocation();
}

function updateBorrowBookLocation() {
    let locEl = document.getElementById('borrow-book-location');
    let bookSel = document.getElementById('borrow-book');
    if (!locEl || !bookSel) {
        return;
    }
    let bookId = parseInt(bookSel.value, 10);
    let book = books.find(function(b) {
        return b.id === bookId;
    });
    let selectedOption = bookSel.options[bookSel.selectedIndex];
    let location = (book && book.location) || (selectedOption ? selectedOption.dataset.location : '') || '';
    if (location) {
        locEl.textContent = location;
        locEl.classList.remove('location-unknown');
    } else {
        locEl.textContent = '未设置馆藏位置';
        locEl.classList.add('location-unknown');
    }
}

async function saveBorrow() {
    let bookId = parseInt(document.getElementById('borrow-book').value, 10);
    let sessionUser = JSON.parse(sessionStorage.getItem('currentUser') || '{}');
    let readerId;
    if (sessionUser.role === '管理员') {
        readerId = parseInt(document.getElementById('borrow-reader').value, 10);
    } else {
        readerId = sessionUser.readerId == null ? NaN : parseInt(sessionUser.readerId, 10);
    }
    let borrowDate = document.getElementById('borrow-date').value;
    let returnDate = document.getElementById('return-date').value;
    let remark = document.getElementById('borrow-remark').value;

    if (isNaN(bookId) || isNaN(readerId) || !borrowDate || !returnDate) {
        alert('请填写完整信息（读者账号需关联读者档案才可借阅）');
        return;
    }

    try {
        let res = await fetchJson('/api/borrows', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                bookId: bookId,
                readerId: readerId,
                borrowDate: borrowDate,
                returnDate: returnDate,
                remark: remark
            })
        });
        if (res && res.ok === false) {
            alert(res.message || '借阅失败');
            return;
        }
        let book = books.find(function(b) {
            return b.id === bookId;
        });
        let location = (res && res.location) || (book && book.location) || '';
        await initData();
        closeModal('borrow-modal');
        if (typeof renderBorrows === 'function' && document.getElementById('borrow-table-body')) {
            renderBorrows(typeof currentBorrowPage !== 'undefined' ? currentBorrowPage : 1);
        }
        if (typeof renderBooks === 'function' && document.getElementById('books-table-body')) {
            renderBooks(typeof currentBookPage !== 'undefined' ? currentBookPage : 1);
        }
        showLocationReminderModal('borrow', location);
    } catch (e) {
        alert('借阅失败：' + e.message);
    }
}
