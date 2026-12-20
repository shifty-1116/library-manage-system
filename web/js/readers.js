let currentReaderPage = 1;
let readerSearchKeyword = '';
let readerSearchType = 'id';
let currentReaderAvatar = '';

document.addEventListener('DOMContentLoaded', async function() {
    let user = checkLogin();
    if (!user) {
        return;
    }
    if (user.role !== '管理员') {
        window.location.href = 'dashboard.jsp';
        return;
    }
    try {
        await initData();
    } catch (e) {
        alert('加载失败：' + e.message);
        return;
    }

    renderReaders(1);

    let logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', function() {
            logout();
        });
    }

    document.getElementById('reader-search-input').addEventListener('keyup', function(e) {
        if (e.key === 'Enter') {
            searchReaders();
        }
    });

    let readerAvatarInput = document.getElementById('reader-avatar');
    if (readerAvatarInput) {
        readerAvatarInput.addEventListener('change', handleReaderAvatarUpload);
    }

    let readerAvatarPreview = document.getElementById('reader-avatar-preview');
    if (readerAvatarPreview) {
        readerAvatarPreview.addEventListener('click', function() {
            document.getElementById('reader-avatar').click();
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

function renderReaders(page) {
    currentReaderPage = page;
    let filtered = readers.filter(function(reader) {
        let value = '';
        switch (readerSearchType) {
            case 'id':
                value = reader.reader_no || '';
                break;
            case 'name':
                value = reader.name || '';
                break;
            case 'phone':
                value = reader.phone || '';
                break;
            case 'department':
                value = reader.department || '';
                break;
        }
        return value.toLowerCase().includes(readerSearchKeyword.toLowerCase());
    });

    let totalPages = Math.ceil(filtered.length / 10);
    let start = (page - 1) * 10;
    let end = start + 10;
    let pageData = filtered.slice(start, end);

    let html = '';
    pageData.forEach(function(reader) {
        let avatarUrl = reader.avatar || 'https://via.placeholder.com/40x40?text=%E5%A4%B4%E5%83%8F';
        let score = typeof reader.credit_score === 'number' ? reader.credit_score : 100;
        let scoreClass = '';
        if (score <= 60) {
            scoreClass = ' score-danger';
        } else if (score <= 90) {
            scoreClass = ' score-warning';
        }
        html += '<tr>' +
            '<td><input type="checkbox" class="reader-checkbox" value="' + reader.id + '"></td>' +
            '<td>' + reader.reader_no + '</td>' +
            '<td>' +
            '<div class="table-avatar">' +
            '<img src="' + avatarUrl + '" alt="' + reader.name + '" onerror="this.src=\'https://via.placeholder.com/40x40?text=%E5%A4%B4%E5%83%8F\'">' +
            '</div>' +
            '</td>' +
            '<td>' + reader.name + '</td>' +
            '<td>' + reader.gender + '</td>' +
            '<td>' + reader.phone + '</td>' +
            '<td>' + reader.email + '</td>' +
            '<td>' + reader.department + '</td>' +
            '<td>' + reader.address + '</td>' +
            '<td class="credit-score-col' + scoreClass + '">' + score + '</td>' +
            '<td>' +
            '<button class="btn btn-primary" onclick="editReader(' + reader.id + ')">编辑</button>' +
            '<button class="btn btn-danger" onclick="confirmDelete(\'reader\', ' + reader.id + ')">删除</button>' +
            '</td>' +
            '</tr>';
    });

    document.getElementById('readers-table-body').innerHTML = html;
    renderPagination('readers-pagination', totalPages, page, renderReaders);
}

function searchReaders() {
    readerSearchKeyword = document.getElementById('reader-search-input').value;
    readerSearchType = document.getElementById('reader-search-type').value;
    renderReaders(1);
}

function showAddReaderModal() {
    document.getElementById('reader-id').value = '';
    document.getElementById('reader-no').value = '';
    document.getElementById('reader-no-group').style.display = 'none';
    document.getElementById('reader-name').value = '';
    document.getElementById('reader-gender').value = '男';
    document.getElementById('reader-phone').value = '';
    document.getElementById('reader-email').value = '';
    document.getElementById('reader-department').value = '';
    document.getElementById('reader-address').value = '';
    document.getElementById('reader-credit-group').style.display = 'none';
    document.getElementById('reader-credit-score').value = '';
    clearReaderAvatar();
    document.getElementById('add-reader-modal').style.display = 'flex';
}

function editReader(id) {
    let reader = readers.find(function(r) {
        return r.id === parseInt(id, 10);
    });
    if (reader) {
        document.getElementById('reader-id').value = reader.id;
        document.getElementById('reader-no').value = reader.reader_no;
        document.getElementById('reader-no-group').style.display = 'block';
        document.getElementById('reader-name').value = reader.name;
        document.getElementById('reader-gender').value = reader.gender;
        document.getElementById('reader-phone').value = reader.phone || '';
        document.getElementById('reader-email').value = reader.email || '';
        document.getElementById('reader-department').value = reader.department || '';
        document.getElementById('reader-address').value = reader.address || '';
        document.getElementById('reader-credit-group').style.display = 'block';
        document.getElementById('reader-credit-score').value = typeof reader.credit_score === 'number' ? reader.credit_score : 100;

        clearReaderAvatar();

        if (reader.avatar) {
            currentReaderAvatar = reader.avatar;
            document.getElementById('reader-avatar-img').src = reader.avatar;
            document.getElementById('reader-avatar-img').style.display = 'block';
            document.getElementById('reader-avatar-placeholder').style.display = 'none';
            document.getElementById('clear-reader-avatar-btn').style.display = 'inline-block';
        }

        document.getElementById('add-reader-modal').style.display = 'flex';
    }
}

function handleReaderAvatarUpload(event) {
    const file = event.target.files[0];
    if (file) {
        compressImage(file, 100).then(function(compressedDataUrl) {
            currentReaderAvatar = compressedDataUrl;
            document.getElementById('reader-avatar-img').src = currentReaderAvatar;
            document.getElementById('reader-avatar-img').style.display = 'block';
            document.getElementById('reader-avatar-placeholder').style.display = 'none';
            document.getElementById('clear-reader-avatar-btn').style.display = 'inline-block';
        }).catch(function(err) {
            console.error('图片压缩失败:', err);
            alert('图片上传失败');
        });
    }
}

function clearReaderAvatar() {
    currentReaderAvatar = '';
    document.getElementById('reader-avatar').value = '';
    document.getElementById('reader-avatar-img').src = '';
    document.getElementById('reader-avatar-img').style.display = 'none';
    document.getElementById('reader-avatar-placeholder').style.display = 'flex';
    document.getElementById('clear-reader-avatar-btn').style.display = 'none';
}

async function saveReader() {
    let id = document.getElementById('reader-id').value;
    let name = document.getElementById('reader-name').value;
    let gender = document.getElementById('reader-gender').value;
    let phone = document.getElementById('reader-phone').value;
    let email = document.getElementById('reader-email').value;
    let department = document.getElementById('reader-department').value;
    let address = document.getElementById('reader-address').value;

    if (!name || !gender || !phone) {
        alert('请填写完整信息');
        return;
    }

    let body = {
        name: name,
        gender: gender,
        phone: phone,
        email: email,
        department: department,
        address: address,
        avatar: currentReaderAvatar || null
    };
    if (id) {
        body.id = parseInt(id, 10);
        body.reader_no = document.getElementById('reader-no').value;
        let creditVal = document.getElementById('reader-credit-score').value;
        if (creditVal !== '') {
            let creditScore = parseInt(creditVal, 10);
            if (isNaN(creditScore) || creditScore < 0 || creditScore > 100) {
                alert('信誉分须在 0-100 之间');
                return;
            }
            body.credit_score = creditScore;
        }
    }

    try {
        await fetchJson('/api/readers', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        await initData();
        closeModal('add-reader-modal');
        clearReaderAvatar();
        renderReaders(currentReaderPage);
        alert('保存成功');
    } catch (e) {
        alert('保存失败：' + e.message);
    }
}

async function deleteReader(id) {
    try {
        await fetchJson('/api/readers?id=' + encodeURIComponent(id), { method: 'DELETE' });
        await initData();
        renderReaders(currentReaderPage);
        alert('删除成功');
    } catch (e) {
        alert('删除失败：' + e.message);
    }
}

async function batchDeleteReaders() {
    let checkboxes = document.querySelectorAll('.reader-checkbox:checked');
    if (checkboxes.length === 0) {
        alert('请选择要删除的读者');
        return;
    }

    window.confirmCallback = async function() {
        try {
            for (let i = 0; i < checkboxes.length; i++) {
                let id = parseInt(checkboxes[i].value, 10);
                await fetchJson('/api/readers?id=' + encodeURIComponent(id), { method: 'DELETE' });
            }
            await initData();
            renderReaders(currentReaderPage);
            alert('批量删除成功');
        } catch (e) {
            alert('批量删除失败：' + e.message);
        }
    };

    document.getElementById('confirm-message').textContent = '确定要删除选中的 ' + checkboxes.length + ' 位读者吗？';
    document.getElementById('confirm-modal').style.display = 'flex';
}

function toggleSelectAllReaders() {
    let checked = document.getElementById('select-all-readers').checked;
    document.querySelectorAll('.reader-checkbox').forEach(function(cb) {
        cb.checked = checked;
    });
}

function confirmDelete(type, id) {
    window.confirmCallback = function() {
        if (type === 'reader') {
            deleteReader(id);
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
