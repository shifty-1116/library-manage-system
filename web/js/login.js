document.addEventListener('DOMContentLoaded', function() {
    refreshCaptcha();

    document.getElementById('captcha-img').addEventListener('click', refreshCaptcha);

    document.getElementById('login-btn').addEventListener('click', function() {
        login();
    });

    document.getElementById('password').addEventListener('keyup', function(e) {
        if (e.key === 'Enter') {
            login();
        }
    });

    document.getElementById('captcha').addEventListener('keyup', function(e) {
        if (e.key === 'Enter') {
            login();
        }
    });
});

function refreshCaptcha() {
    var ctx = typeof window.APP_CONTEXT === 'string' ? window.APP_CONTEXT : '';
    document.getElementById('captcha-img').src = ctx + '/captcha.jsp?t=' + Date.now();
    document.getElementById('captcha').value = '';
}

function showLoginError(message) {
    document.getElementById('login-error').textContent = message || '账号或密码错误';
    document.getElementById('login-error').style.display = 'block';
}

async function login() {
    let username = document.getElementById('username').value.trim();
    let password = document.getElementById('password').value;
    let captcha = document.getElementById('captcha').value.trim();

    if (!username || !password) {
        showLoginError('请输入用户名和密码');
        return;
    }
    if (!captcha) {
        showLoginError('请输入验证码');
        return;
    }

    try {
        let res = await fetch(resolveApiUrl('/api/login'), {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            credentials: 'same-origin',
            body: JSON.stringify({ username: username, password: password, captcha: captcha })
        });
        if (!res.ok) {
            showLoginError(res.status === 404 ? '登录接口不可用，请先运行 build.ps1 并重新部署' : '账号或密码错误');
            refreshCaptcha();
            return;
        }
        let data = await res.json();
        if (!data.ok) {
            showLoginError(data.message || '账号或密码错误');
            refreshCaptcha();
            return;
        }
        document.getElementById('login-error').style.display = 'none';

        let u = data.user;
        sessionStorage.setItem('currentUser', JSON.stringify({
            username: u.username,
            role: u.role,
            readerId: u.readerId == null ? null : u.readerId,
            loginTime: new Date().toLocaleString(),
            avatar: null
        }));

        if (u.role === '读者' && u.showCreditWarning) {
            sessionStorage.setItem('creditWarning', JSON.stringify({
                creditScore: u.creditScore,
                borrowBanUntil: u.borrowBanUntil || null,
                borrowBanned: !!u.borrowBanned
            }));
        }

        window.location.href = 'dashboard.jsp';
    } catch (e) {
        console.error(e);
        showLoginError('登录失败，请稍后重试');
        refreshCaptcha();
    }
}

async function register() {
    let username = document.getElementById('register-username').value;
    let password = document.getElementById('register-password').value;
    let confirmPassword = document.getElementById('register-confirm').value;

    if (!username || !password) {
        alert('请填写完整信息');
        return;
    }

    if (password !== confirmPassword) {
        alert('两次密码不一致');
        return;
    }

    try {
        let res = await fetch(resolveApiUrl('/api/register'), {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            credentials: 'same-origin',
            body: JSON.stringify({ username: username, password: password })
        });
        let data = await res.json();
        if (!data.ok) {
            alert(data.message || '注册失败');
            return;
        }
        let readerNo = data.user && data.user.readerNo ? data.user.readerNo : '';
        alert(readerNo ? ('注册成功！您的读者编号为 ' + readerNo + '，请登录') : '注册成功！请登录');
        closeModal('register-modal');
    } catch (e) {
        alert('注册失败：' + e.message);
    }
}

async function forgotPassword() {
    let adminUsername = document.getElementById('forgot-admin-username').value.trim();
    let adminPassword = document.getElementById('forgot-admin-password').value;
    let username = document.getElementById('forgot-username').value.trim();
    let newPassword = document.getElementById('forgot-new-password').value;
    let confirmPassword = document.getElementById('forgot-confirm').value;

    if (!adminUsername || !adminPassword || !username || !newPassword) {
        alert('请填写完整信息');
        return;
    }

    if (newPassword !== confirmPassword) {
        alert('两次新密码不一致');
        return;
    }

    try {
        let res = await fetch(resolveApiUrl('/api/change-password'), {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            credentials: 'same-origin',
            body: JSON.stringify({
                adminUsername: adminUsername,
                adminPassword: adminPassword,
                username: username,
                newPassword: newPassword
            })
        });
        let data = await res.json();
        if (!data.ok) {
            alert(data.message || '修改失败');
            return;
        }
        alert('密码修改成功！');
        closeModal('forgot-modal');
    } catch (e) {
        alert('修改失败：' + e.message);
    }
}

function closeModal(modalId) {
    document.getElementById(modalId).style.display = 'none';
}

function showRegisterModal() {
    document.getElementById('register-modal').style.display = 'flex';
}

function showForgotPasswordModal() {
    document.getElementById('forgot-modal').style.display = 'flex';
}
