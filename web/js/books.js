let currentBookPage = 1;
let bookSearchKeyword = '';
let bookSearchType = 'id';
let currentBookCover = '';

document.addEventListener('DOMContentLoaded', async function() {
    if (!checkLogin()) {
        return;
    }
    let sessionUser = checkLogin();
    window.__booksIsAdmin = sessionUser && sessionUser.role === '管理员';
    if (!window.__booksIsAdmin) {
        let addBtn = document.querySelector('.search-container .btn-success');
        if (addBtn) {
            addBtn.style.display = 'none';
        }
        let batchDel = document.querySelector('.search-container .btn-danger');
        if (batchDel) {
            batchDel.style.display = 'none';
        }
        let selAll = document.getElementById('select-all-books');
        if (selAll && selAll.parentElement) {
            selAll.parentElement.style.display = 'none';
        }
    }
    try {
        await initData();
    } catch (e) {
        alert('加载失败：' + e.message);
        return;
    }

    renderBooks(1);

    let logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', function() {
            logout();
        });
    }

    document.getElementById('book-search-input').addEventListener('keyup', function(e) {
        if (e.key === 'Enter') {
            searchBooks();
        }
    });

    let bookCoverInput = document.getElementById('book-cover');
    if (bookCoverInput) {
        bookCoverInput.addEventListener('change', handleBookCoverUpload);
    }

    let bookCoverPreview = document.getElementById('book-cover-preview');
    if (bookCoverPreview) {
        bookCoverPreview.addEventListener('click', function() {
            document.getElementById('book-cover').click();
        });
    }

    document.getElementById('confirm-yes').addEventListener('click', function() {
        if (window.confirmCallback) {
            window.confirmCallback();
        }
        closeModal('confirm-modal');
    });

    document.getElementById('confirm-no').addEventListener('click', function() {
        closeModal('confirm-modal');
    });
});

function renderBooks(page) {
    currentBookPage = page;
    let filtered = books.filter(function(book) {
        let value = '';
        switch (bookSearchType) {
            case 'id':
                value = book.book_no || '';
                break;
            case 'name':
                value = book.name || '';
                break;
            case 'author':
                value = book.author || '';
                break;
            case 'category':
                value = book.category || '';
                break;
            case 'location':
                value = book.location || '';
                break;
        }
        return value.toLowerCase().includes(bookSearchKeyword.toLowerCase());
    });

    let totalPages = Math.ceil(filtered.length / 10);
    let start = (page - 1) * 10;
    let end = start + 10;
    let pageData = filtered.slice(start, end);

    let isAdmin = typeof window.__booksIsAdmin === 'boolean' ? window.__booksIsAdmin : true;
    let html = '';
    pageData.forEach(function(book) {
        let statusClass = book.stock > 0 ? 'status-available' : 'status-borrowed';
        let statusText = book.stock > 0 ? '可借' : '已借完';
        let stockClass = book.stock < 5 && book.stock > 0 ? 'status-warning' : '';
        let priceNum = typeof book.price === 'number' ? book.price : parseFloat(book.price || 0);
        let locationHtml = book.location
            ? '<span class="location-badge">' + book.location + '</span>'
            : '<span class="location-badge location-unknown">未设置</span>';

        let borrowBtn = '';
        if (book.stock > 0) {
            borrowBtn = '<button type="button" class="btn btn-success" onclick="showBorrowModal(' + book.id + ')">借阅</button>';
        }

        html += '<tr>' +
            (isAdmin ? '<td><input type="checkbox" class="book-checkbox" value="' + book.id + '"></td>' : '') +
            '<td>' + book.book_no + '</td>' +
            '<td>' + book.name + '</td>' +
            '<td>' + book.author + '</td>' +
            '<td>' + book.publisher + '</td>' +
            '<td>' + (book.category || '') + '</td>' +
            '<td>' + locationHtml + '</td>' +
            '<td>¥' + priceNum.toFixed(2) + '</td>' +
            '<td class="' + stockClass + '">' + book.stock + '</td>' +
            '<td><span class="status ' + statusClass + '">' + statusText + '</span></td>' +
            '<td>' +
            (isAdmin ? '<button type="button" class="btn btn-primary" onclick="editBook(' + book.id + ')">编辑</button>' +
                '<button type="button" class="btn btn-danger" onclick="confirmDelete(\'book\', ' + book.id + ')">删除</button>' : '') +
            borrowBtn +
            '</td>' +
            '</tr>';
    });

    document.getElementById('books-table-body').innerHTML = html;
    renderPagination('books-pagination', totalPages, page, renderBooks);
}

function searchBooks() {
    bookSearchKeyword = document.getElementById('book-search-input').value;
    bookSearchType = document.getElementById('book-search-type').value;
    renderBooks(1);
}

function showAddBookModal() {
    document.getElementById('book-id').value = '';
    document.getElementById('book-no').value = '';
    document.getElementById('book-no-group').style.display = 'none';
    document.getElementById('book-name').value = '';
    document.getElementById('book-author').value = '';
    document.getElementById('book-publisher').value = '';
    document.getElementById('book-date').value = '';
    document.getElementById('book-price').value = '';
    document.getElementById('book-stock').value = '';
    document.getElementById('book-location').value = '';
    document.getElementById('book-desc').value = '';
    clearBookCover();
    fillCategorySelect('book-category');
    document.getElementById('add-book-modal').style.display = 'flex';
}

function editBook(id) {
    let book = books.find(function(b) {
        return b.id === id;
    });
    if (book) {
        document.getElementById('book-id').value = book.id;
        document.getElementById('book-no').value = book.book_no;
        document.getElementById('book-no-group').style.display = 'block';
        document.getElementById('book-name').value = book.name;
        document.getElementById('book-author').value = book.author;
        document.getElementById('book-publisher').value = book.publisher;
        document.getElementById('book-date').value = book.publishDate || '';
        document.getElementById('book-price').value = book.price;
        document.getElementById('book-stock').value = book.stock;
        document.getElementById('book-location').value = book.location || '';
        document.getElementById('book-desc').value = book.desc || '';
        fillCategorySelect('book-category', book.category);

        if (book.cover) {
            document.getElementById('book-cover-img').src = book.cover;
            document.getElementById('book-cover-img').style.display = 'block';
            document.getElementById('book-cover-placeholder').style.display = 'none';
            document.getElementById('clear-book-cover-btn').style.display = 'inline-block';
            currentBookCover = book.cover;
        } else {
            clearBookCover();
        }

        document.getElementById('add-book-modal').style.display = 'flex';
    }
}

function handleBookCoverUpload(event) {
    const file = event.target.files[0];
    if (file) {
        compressImage(file, 100).then(function(compressedDataUrl) {
            currentBookCover = compressedDataUrl;
            document.getElementById('book-cover-img').src = currentBookCover;
            document.getElementById('book-cover-img').style.display = 'block';
            document.getElementById('book-cover-placeholder').style.display = 'none';
            document.getElementById('clear-book-cover-btn').style.display = 'inline-block';
        }).catch(function(err) {
            console.error('图片压缩失败:', err);
            alert('封面上传失败');
        });
    }
}

function clearBookCover() {
    currentBookCover = '';
    document.getElementById('book-cover').value = '';
    document.getElementById('book-cover-img').src = '';
    document.getElementById('book-cover-img').style.display = 'none';
    document.getElementById('book-cover-placeholder').style.display = 'flex';
    document.getElementById('clear-book-cover-btn').style.display = 'none';
}

async function saveBook() {
    let id = document.getElementById('book-id').value;
    let name = document.getElementById('book-name').value;
    let author = document.getElementById('book-author').value;
    let publisher = document.getElementById('book-publisher').value;
    let publishDate = document.getElementById('book-date').value;
    let price = parseFloat(document.getElementById('book-price').value);
    let category = document.getElementById('book-category').value;
    let stock = parseInt(document.getElementById('book-stock').value, 10);
    let location = document.getElementById('book-location').value.trim();
    let desc = document.getElementById('book-desc').value;

    if (!name || !author || !publisher || !publishDate || isNaN(price) || !category || isNaN(stock) || !location) {
        alert('请填写完整信息（含馆藏位置）');
        return;
    }

    let body = {
        name: name,
        author: author,
        publisher: publisher,
        publishDate: publishDate,
        price: price,
        category: category,
        stock: stock,
        location: location,
        desc: desc,
        cover: currentBookCover || null
    };
    if (id) {
        body.id = parseInt(id, 10);
    }

    try {
        await fetchJson('/api/books', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        await initData();
        closeModal('add-book-modal');
        clearBookCover();
        renderBooks(currentBookPage);
        alert('保存成功');
    } catch (e) {
        alert('保存失败：' + e.message);
    }
}

async function deleteBook(id) {
    try {
        await fetchJson('/api/books?id=' + encodeURIComponent(id), { method: 'DELETE' });
        await initData();
        renderBooks(currentBookPage);
        alert('删除成功');
    } catch (e) {
        alert('删除失败：' + e.message);
    }
}

async function batchDeleteBooks() {
    let checkboxes = document.querySelectorAll('.book-checkbox:checked');
    if (checkboxes.length === 0) {
        alert('请选择要删除的图书');
        return;
    }

    window.confirmCallback = async function() {
        try {
            for (let i = 0; i < checkboxes.length; i++) {
                let id = parseInt(checkboxes[i].value, 10);
                await fetchJson('/api/books?id=' + encodeURIComponent(id), { method: 'DELETE' });
            }
            await initData();
            renderBooks(currentBookPage);
            alert('批量删除成功');
        } catch (e) {
            alert('批量删除失败：' + e.message);
        }
    };

    document.getElementById('confirm-message').textContent = '确定要删除选中的 ' + checkboxes.length + ' 本图书吗？';
    document.getElementById('confirm-modal').style.display = 'flex';
}

function toggleSelectAllBooks() {
    let checked = document.getElementById('select-all-books').checked;
    document.querySelectorAll('.book-checkbox').forEach(function(cb) {
        cb.checked = checked;
    });
}

function confirmDelete(type, id) {
    window.confirmCallback = function() {
        if (type === 'book') {
            deleteBook(id);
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

function fillCategorySelect(selectId, selectedValue) {
    let select = document.getElementById(selectId);
    select.innerHTML = '';

    categories.forEach(function(cat) {
        let option = document.createElement('option');
        option.value = cat.name;
        option.textContent = cat.name;
        if (selectedValue === cat.name) {
            option.selected = true;
        }
        select.appendChild(option);
    });
}
