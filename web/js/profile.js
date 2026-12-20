document.addEventListener('DOMContentLoaded', async function() {
    let user = JSON.parse(sessionStorage.getItem('currentUser') || 'null');
    if (!user) {
        window.location.href = 'index.jsp';
        return;
    }

    try {
        let me = await fetchJson('/api/me');
        if (me && me.user) {
            if (me.user.avatar) {
                user.avatar = me.user.avatar;
                sessionStorage.setItem('currentUser', JSON.stringify(user));
            }
            if (me.user.readerId != null) {
                user.readerId = me.user.readerId;
                sessionStorage.setItem('currentUser', JSON.stringify(user));
            }
        }
    } catch (e) {
        console.warn(e);
    }

    try {
        await initData();
    } catch (e) {
        alert('加载失败：' + e.message);
        return;
    }

    loadProfile();
    loadCreditSection();
    loadMyBorrows();

    let editContactBtn = document.getElementById('reader-edit-contact-btn');
    if (editContactBtn) {
        editContactBtn.addEventListener('click', openEditReaderContactModal);
    }
    let saveContactBtn = document.getElementById('profile-save-contact-btn');
    if (saveContactBtn) {
        saveContactBtn.addEventListener('click', saveProfileReaderContact);
    }

    let changePasswordBtn = document.getElementById('reader-change-password-btn');
    if (changePasswordBtn) {
        changePasswordBtn.addEventListener('click', openChangePasswordModal);
    }
    let savePasswordBtn = document.getElementById('profile-save-password-btn');
    if (savePasswordBtn) {
        savePasswordBtn.addEventListener('click', saveProfilePassword);
    }

    let logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) {
        logoutBtn.addEventListener('click', function() {
            logout();
        });
    }

    let avatarInput = document.getElementById('profile-avatar');
    if (avatarInput) {
        avatarInput.addEventListener('change', handleProfileAvatarUpload);
    }

    let avatarPreview = document.getElementById('profile-avatar-preview');
    if (avatarPreview) {
        avatarPreview.addEventListener('click', function() {
            document.getElementById('profile-avatar').click();
        });
    }
});

function loadProfile() {
    let user = JSON.parse(sessionStorage.getItem('currentUser'));
    if (!user) {
        return;
    }

    document.getElementById('profile-username').textContent = user.username;
    document.getElementById('profile-role').textContent = user.role;
    document.getElementById('login-time').textContent = user.loginTime || '';

    if (user.avatar) {
        document.getElementById('profile-avatar-img').src = user.avatar;
        document.getElementById('profile-avatar-img').style.display = 'block';
        document.getElementById('profile-avatar-placeholder').style.display = 'none';
    }

    loadReaderProfileSection();
}

function loadReaderProfileSection() {
    let sec = document.getElementById('reader-profile-section');
    if (!sec) {
        return;
    }
    let user = JSON.parse(sessionStorage.getItem('currentUser') || 'null');
    if (!user || user.role !== '读者' || user.readerId == null) {
        sec.style.display = 'none';
        return;
    }
    sec.style.display = 'block';
    let reader = readers.find(function(r) {
        return r.id === user.readerId;
    });
    let dash = '—';
    if (!reader) {
        document.getElementById('profile-reader-no').textContent = dash;
        document.getElementById('profile-reader-name').textContent = dash;
        document.getElementById('profile-reader-phone').textContent = dash;
        document.getElementById('profile-reader-email').textContent = dash;
        document.getElementById('profile-reader-department').textContent = dash;
        document.getElementById('profile-reader-address').textContent = dash;
        return;
    }
    document.getElementById('profile-reader-no').textContent = reader.reader_no || dash;
    document.getElementById('profile-reader-name').textContent = reader.name || dash;
    document.getElementById('profile-reader-phone').textContent = reader.phone || dash;
    document.getElementById('profile-reader-email').textContent = reader.email || dash;
    document.getElementById('profile-reader-department').textContent = reader.department || dash;
    document.getElementById('profile-reader-address').textContent = reader.address || dash;
}

function openEditReaderContactModal() {
    let user = JSON.parse(sessionStorage.getItem('currentUser') || 'null');
    if (!user || user.role !== '读者' || user.readerId == null) {
        return;
    }
    let reader = readers.find(function(r) {
        return r.id === user.readerId;
    });
    if (!reader) {
        alert('未找到读者档案，请稍后重试或联系管理员');
        return;
    }
    document.getElementById('profile-edit-phone').value = reader.phone || '';
    document.getElementById('profile-edit-email').value = reader.email || '';
    document.getElementById('profile-edit-department').value = reader.department || '';
    document.getElementById('profile-edit-address').value = reader.address || '';
    showModal('profile-reader-contact-modal');
}

function openChangePasswordModal() {
    let user = JSON.parse(sessionStorage.getItem('currentUser') || 'null');
    if (!user || user.role !== '读者') {
        return;
    }
    document.getElementById('profile-old-password').value = '';
    document.getElementById('profile-new-password').value = '';
    document.getElementById('profile-confirm-password').value = '';
    showModal('profile-change-password-modal');
}

async function saveProfilePassword() {
    let user = JSON.parse(sessionStorage.getItem('currentUser') || 'null');
    if (!user || user.role !== '读者') {
        return;
    }

    let oldPassword = document.getElementById('profile-old-password').value;
    let newPassword = document.getElementById('profile-new-password').value;
    let confirmPassword = document.getElementById('profile-confirm-password').value;

    if (!oldPassword || !newPassword) {
        alert('请填写完整信息');
        return;
    }
    if (newPassword !== confirmPassword) {
        alert('两次新密码不一致');
        return;
    }
    if (oldPassword === newPassword) {
        alert('新密码不能与原密码相同');
        return;
    }

    try {
        let data = await fetchJson('/api/self-change-password', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ oldPassword: oldPassword, newPassword: newPassword })
        });
        if (!data.ok) {
            alert(data.message || '修改失败');
            return;
        }
        closeModal('profile-change-password-modal');
        alert('密码修改成功！');
    } catch (e) {
        alert('修改失败：' + e.message);
    }
}

async function saveProfileReaderContact() {
    let user = JSON.parse(sessionStorage.getItem('currentUser') || 'null');
    if (!user || user.role !== '读者' || user.readerId == null) {
        return;
    }
    let reader = readers.find(function(r) {
        return r.id === user.readerId;
    });
    if (!reader) {
        alert('未找到读者档案');
        return;
    }

    let phone = document.getElementById('profile-edit-phone').value.trim();
    let email = document.getElementById('profile-edit-email').value.trim();
    let department = document.getElementById('profile-edit-department').value.trim();
    let address = document.getElementById('profile-edit-address').value.trim();

    let body = {
        id: reader.id,
        reader_no: reader.reader_no,
        name: reader.name,
        gender: reader.gender || '男',
        phone: phone || null,
        email: email || null,
        department: department || null,
        address: address || null
    };
    if (reader.avatar) {
        body.avatar = reader.avatar;
    }

    try {
        await fetchJson('/api/readers', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        await initData();
        loadReaderProfileSection();
        loadCreditSection();
        closeModal('profile-reader-contact-modal');
        alert('联系信息已保存');
    } catch (e) {
        alert('保存失败：' + e.message);
    }
}

function loadMyBorrows() {
    let user = JSON.parse(sessionStorage.getItem('currentUser'));
    if (!user) {
        return;
    }

    let myBorrows;
    if (user.role === '管理员') {
        myBorrows = borrows;
    } else {
        let rid = user.readerId;
        if (rid == null) {
            myBorrows = [];
        } else {
            myBorrows = borrows.filter(function(b) {
                return b.readerId === rid;
            });
        }
    }

    let tbody = document.getElementById('my-borrows-body');
    tbody.innerHTML = '';

    if (myBorrows.length === 0) {
        tbody.innerHTML = '<tr><td colspan="4" style="text-align: center;">暂无借阅记录</td></tr>';
        return;
    }

    myBorrows.forEach(function(borrow) {
        let book = books.find(function(b) {
            return b.id === borrow.bookId;
        });
        let bookName = book ? book.name : (borrow.bookName || '未知图书');

        let statusClass = '';
        let statusText = borrow.status || '';
        if (borrow.status === '逾期') {
            statusClass = 'overdue';
        } else if (borrow.status === '已归还') {
            statusClass = 'returned';
        }

        let row = '<tr>' +
            '<td>' + bookName + '</td>' +
            '<td>' + borrow.borrowDate + '</td>' +
            '<td>' + borrow.returnDate + '</td>' +
            '<td><span class="status ' + statusClass + '">' + statusText + '</span></td>' +
            '</tr>';
        tbody.innerHTML += row;
    });
}

async function returnBook(borrowId) {
    try {
        let res = await fetchJson('/api/borrow/return?id=' + encodeURIComponent(borrowId), {
            method: 'POST'
        });
        if (res && res.ok === false) {
            alert(res.message || '归还失败');
            return;
        }
        await initData();
        showLocationReminderModal('return', res.location || '');
        loadMyBorrows();
        loadCreditSection();
    } catch (e) {
        alert('归还失败：' + e.message);
    }
}

async function handleProfileAvatarUpload(event) {
    const file = event.target.files[0];
    if (!file) {
        return;
    }
    try {
        let compressedDataUrl = await compressImage(file, 100);
        let user = JSON.parse(sessionStorage.getItem('currentUser'));
        if (!user || user.readerId == null) {
            alert('当前账号未关联读者档案，无法保存头像');
            return;
        }
        let reader = readers.find(function(r) {
            return r.id === user.readerId;
        });
        if (!reader) {
            alert('未找到读者信息');
            return;
        }

        let body = {
            id: reader.id,
            reader_no: reader.reader_no,
            name: reader.name,
            gender: reader.gender,
            phone: reader.phone || '',
            email: reader.email || '',
            department: reader.department || '',
            address: reader.address || '',
            avatar: compressedDataUrl
        };

        await fetchJson('/api/readers', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });

        user.avatar = compressedDataUrl;
        sessionStorage.setItem('currentUser', JSON.stringify(user));
        await initData();

        document.getElementById('profile-avatar-img').src = compressedDataUrl;
        document.getElementById('profile-avatar-img').style.display = 'block';
        document.getElementById('profile-avatar-placeholder').style.display = 'none';

        alert('头像更新成功！');
    } catch (e) {
        console.error(e);
        alert('头像上传失败：' + e.message);
    }
}

var CREDIT_RULES_TEXT = '信誉分规则：\n' +
    '· 初始信誉分 100 分\n' +
    '· 图书逾期一次 -5 分\n' +
    '· 借书并按时归还 +3 分\n' +
    '· 信誉分 ≤90：登录后弹窗提醒\n' +
    '· 信誉分 ≤85：限制借书 3 日\n' +
    '· 信誉分 ≤70：限制借书 7 日\n' +
    '· 信誉分 ≤60：限制借书 30 日\n' +
    '· 限制期满后可继续借书；加分不会触发新的处罚';

function loadCreditSection() {
    let card = document.getElementById('credit-card');
    if (!card) {
        return;
    }
    let user = JSON.parse(sessionStorage.getItem('currentUser') || 'null');
    if (!user || user.role !== '读者' || user.readerId == null) {
        card.style.display = 'none';
        return;
    }
    let reader = readers.find(function(r) {
        return r.id === user.readerId;
    });
    if (!reader) {
        card.style.display = 'none';
        return;
    }

    card.style.display = 'block';
    let score = typeof reader.credit_score === 'number' ? reader.credit_score : 100;
    let scoreEl = document.getElementById('credit-score-value');
    scoreEl.textContent = String(score);
    scoreEl.classList.remove('score-warning', 'score-danger');
    if (score <= 60) {
        scoreEl.classList.add('score-danger');
    } else if (score <= 90) {
        scoreEl.classList.add('score-warning');
    }

    let helpEl = document.getElementById('credit-score-help');
    if (helpEl && !helpEl.querySelector('.credit-tooltip')) {
        helpEl.innerHTML = '?<div class="credit-tooltip">' + CREDIT_RULES_TEXT.replace(/\n/g, '<br>') + '</div>';
    }

    let statusEl = document.getElementById('credit-status-text');
    let banEl = document.getElementById('credit-ban-info');
    if (score >= 91) {
        statusEl.textContent = '信誉良好';
    } else if (score >= 86) {
        statusEl.textContent = '信誉偏低，请注意按时还书';
    } else if (score >= 71) {
        statusEl.textContent = '信誉较低，请尽快改善';
    } else if (score >= 61) {
        statusEl.textContent = '信誉很低，借书可能受限';
    } else {
        statusEl.textContent = '信誉极低，借书可能长期受限';
    }

    let banUntil = reader.borrow_ban_until;
    let banned = false;
    if (banUntil) {
        let today = new Date();
        today.setHours(0, 0, 0, 0);
        let banDate = new Date(banUntil + 'T00:00:00');
        banned = banDate > today;
    }
    if (banned && banEl) {
        banEl.style.display = 'block';
        banEl.textContent = '借书受限中，解禁日期：' + banUntil;
    } else if (banEl) {
        banEl.style.display = 'none';
    }
}
