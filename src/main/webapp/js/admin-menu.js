// Admin Menu Management JavaScript
// Handles loading menu items, forms, and CRUD operations

document.addEventListener('DOMContentLoaded', function() {
    // Initialize category selector
    initCategorySelector();

    // Initialize add item form
    initAddItemForm();

    // Load existing menu items
    loadExistingItems();
});

/**
 * Initialize category selector in add form.
 */
function initCategorySelector() {
    const categorySelect = document.getElementById('categoryId');
    if (!categorySelect) return;

    // Fetch categories from API
    fetch('/categories')
        .then(response => response.json())
        .then(categories => {
            categories.forEach(category => {
                const option = document.createElement('option');
                option.value = category.categoryId;
                option.textContent = category.name;
                categorySelect.appendChild(option);
            });
        })
        .catch(error => {
            console.error('Error loading categories:', error);
        });
}

/**
 * Initialize add item form submission.
 */
function initAddItemForm() {
    const form = document.getElementById('addItemForm');
    if (!form) return;

    form.addEventListener('submit', async function(e) {
        e.preventDefault();

        const formData = {
            foodName: document.getElementById('foodName').value.trim(),
            price: parseFloat(document.getElementById('price').value),
            preparationTime: parseInt(document.getElementById('preparationTime').value),
            description: document.getElementById('description').value.trim(),
            imageUrl: document.getElementById('imageUrl').value.trim() || null,
            categoryId: parseInt(document.getElementById('categoryId').value),
            isAvailable: document.getElementById('isAvailable').checked
        };

        // Basic validation
        if (!formData.foodName || isNaN(formData.price) || formData.price <= 0) {
            showToast('error', 'Please fill in all required fields correctly');
            return;
        }

        try {
            const response = await fetch('/menu/add', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(formData)
            });

            const result = await response.json();

            if (response.ok && result.success) {
                showToast('success', 'Menu item added successfully!');
                form.reset();
                loadExistingItems();
                // Re-initialize category selector with new data
                initCategorySelector();
            } else {
                showToast('error', result.message || 'Failed to add menu item');
            }
        } catch (error) {
            console.error('Error adding menu item:', error);
            showToast('error', 'Server error. Please try again.');
        }
    });
}

/**
 * Load existing menu items into the table.
 */
async function loadExistingItems() {
    const tbody = document.getElementById('existingItemsBody');
    if (!tbody) return;

    try {
        const response = await fetch('/menu');
        if (!response.ok) {
            throw new Error('Failed to load menu items');
        }

        const items = await response.json();

        if (items.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="7" class="text-center py-4">
                        <div class="empty-state small">
                            <i class="bi bi-file-text text-muted mb-2"></i>
                            <span>No menu items found. Add a new item above.</span>
                        </div>
                    </td>
                </tr>
            `;
            return;
        }

        let html = '';
        items.forEach((item, index) => {
            const isAvailable = item.available;
            const availabilityClass = isAvailable ? 'text-success' : 'text-danger';
            const availabilityText = isAvailable ? 'Available' : 'Unavailable';
            const availabilityBadge = isAvailable ?
                '<span class="badge bg-success ms-2">Available</span>' :
                '<span class="badge bg-danger ms-2">Unavailable</span>';

            html += `
                <tr>
                    <td>${index + 1}</td>
                    <td>${item.foodName}</td>
                    <td>${item.categoryName || 'Uncategorized'}</td>
                    <td>₹${item.price.toFixed(2)}</td>
                    <td>${item.preparationTime} min</td>
                    <td><span class="badge ${availabilityClass}">${availabilityText}</span>${availabilityBadge}</td>
                    <td>
                        <div class="btn-group btn-group-sm">
                            <button class="btn btn-outline-primary" onclick="editItem(${item.foodId})">
                                <i class="bi bi-pencil"></i> Edit
                            </button>
                            <button class="btn btn-outline-danger" onclick="deleteItem(${item.foodId})">
                                <i class="bi bi-trash"></i> Delete
                            </button>
                        </div>
                    </td>
                </tr>
            `;
        });

        tbody.innerHTML = html;

    } catch (error) {
        console.error('Error loading menu items:', error);
        tbody.innerHTML = `
            <tr>
                <td colspan="7" class="text-center py-4">
                    <div class="alert alert-danger">
                        <i class="bi bi-exclamation-circle me-2"></i>
                        Failed to load menu items. Please try again.
                    </div>
                </td>
            </tr>
        `;
    }
}

/**
 * Edit item - show form with pre-filled data.
 */
function editItem(foodId) {
    // In a full implementation, this would fetch the item and show an edit modal
    showToast('info', `Edit item ${foodId} functionality coming soon`);
}

/**
 * Delete item.
 */
function deleteItem(foodId) {
    if (!confirm('Are you sure you want to delete this menu item?')) {
        return;
    }

    fetch(`/menu/${foodId}`, {
        method: 'DELETE',
        headers: {
            'Content-Type': 'application/json',
        }
    })
    .then(response => response.json())
    .then(result => {
        if (result.success) {
            showToast('success', 'Menu item deleted successfully!');
            loadExistingItems();
        } else {
            showToast('error', result.message || 'Failed to delete menu item');
        }
    })
    .catch(error => {
        console.error('Error deleting menu item:', error);
        showToast('error', 'Server error. Please try again.');
    });
}

/**
 * Show toast notification.
 */
function showToast(type, message) {
    // Check if toast container already exists
    let toastContainer = document.getElementById('adminToastContainer');
    if (!toastContainer) {
        const container = document.createElement('div');
        container.id = 'adminToastContainer';
        container.innerHTML = `
            <div class="toast" role="alert" aria-live="assertive" aria-atomic="true">
                <div class="toast-header">
                    <i class="bi ${type === 'success' ? 'bi-check-circle' : 'bi-exclamation-circle'} me-2"></i>
                    <strong class="me-auto">Restaurant OS Admin</strong>
                    <button type="button" class="btn-close" data-bs-dismiss="toast" aria-label="Close"></button>
                </div>
                <div class="toast-body">
                    ${message}
                </div>
            </div>
        `;
        document.body.appendChild(container);
        toastContainer = document.getElementById('adminToastContainer');
    }

    const toastEl = toastContainer.querySelector('.toast');
    if (toastEl) {
        const newToast = new bootstrap.Toast(toastEl);
        newToast.show();
    }
}