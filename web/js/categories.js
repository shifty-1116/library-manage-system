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

    renderCategories();

    document.getElementById('logout-btn').addEventListener('click', function() {
        logout();
    });

    document.getElementById('category-search-input').addEventListener('keyup', function(e) {
        if (e.key === 'Enter') {
            searchCategories();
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

function renderCategories() {
    let keyword = document.getElementById('category-search-input').value.toLowerCase();
    let filtered = categories.filter(function(c) {
        return c.name.toLowerCase().includes(keyword);
    });

    let html = '';
    filtered.forEach(function(category) {
        let bookCount = books.filter(function(b) {
            return b.category === category.name;
        }).length;
        html += '<tr>' +
            '<td>' + category.name + '</td>' +
            '<td>' + (category.desc || '') + '</td>' +
            '<td>' + bookCount + '</td>' +
            '<td>' +
            '<button class="btn btn-primary" onclick="editCategory(' + category.id + ')">编辑</button>' +
            '<button class="btn btn-danger" onclick="confirmDelete(\'category\', ' + category.id + ')">删除</button>' +
            '</td>' +
            '</tr>';
    });

    document.getElementById('categories-table-body').innerHTML = html;
}

function searchCategories() {
    renderCategories();
}

function showAddCategoryModal() {
    document.getElementById('category-id').value = '';
    document.getElementById('category-name').value = '';
    document.getElementById('category-desc').value = '';
    document.getElementById('add-category-modal').style.display = 'flex';
}

function editCategory(id) {
    let category = categories.find(function(c) {
        return c.id === id;
    });
    if (category) {
        document.getElementById('category-id').value = category.id;
        document.getElementById('category-name').value = category.name;
        document.getElementById('category-desc').value = category.desc || '';
        document.getElementById('add-category-modal').style.display = 'flex';
    }
}

async function saveCategory() {
    let id = document.getElementById('category-id').value;
    let name = document.getElementById('category-name').value;
    let desc = document.getElementById('category-desc').value;

    if (!name) {
        alert('请输入分类名称');
        return;
    }

    let body = { name: name, desc: desc };
    if (id) {
        body.id = parseInt(id, 10);
    }

    try {
        await fetchJson('/api/categories', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(body)
        });
        await initData();
        closeModal('add-category-modal');
        renderCategories();
        alert('保存成功');
    } catch (e) {
        alert('保存失败：' + e.message);
    }
}

async function deleteCategory(id) {
    try {
        let res = await fetchJson('/api/categories?id=' + encodeURIComponent(id), { method: 'DELETE' });
        if (res && res.ok === false) {
            alert(res.message || '删除失败');
            return;
        }
        await initData();
        renderCategories();
        alert('删除成功');
    } catch (e) {
        alert('删除失败：' + e.message);
    }
}

function confirmDelete(type, id) {
    window.confirmCallback = function() {
        switch (type) {
            case 'category':
                deleteCategory(id);
                break;
        }
        document.getElementById('confirm-modal').style.display = 'none';
    };

    document.getElementById('confirm-message').textContent = '确定要删除吗？';
    document.getElementById('confirm-modal').style.display = 'flex';
}
