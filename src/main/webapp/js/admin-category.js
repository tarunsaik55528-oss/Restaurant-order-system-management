// Admin Category Management JavaScript
// Handles category CRUD operations

document.addEventListener('DOMContentLoaded', function() {
    initCategorySelector();
    loadExistingCategories();
    initAddCategoryForm();
});

/**
 * Initialize category selector (if used in other forms).
 */
function initCategorySelector() {
    // Can be extended for other forms that need category selection
}

/**
 * Initialize add category form submission.
 */
function initAddCategoryForm() {
    const form = document.getElementById('addCategoryForm');
    if (!form) return;

    form.addEventListener('submit', async function(e) {
        e.preventDefault();

        const categoryName = document.getElementById('categoryName').value.trim();
        const categoryDescription = document.getElementById('categoryDescription').value.trim();
        const categoryImage = document.getElementById('categoryImage').value.trim() || null;

        if (!categoryName) {
            showToast('error', 'Category name is required');
            return;
        }

        const formData = {
            name: categoryName,
            description: categoryDescription,
            imageUrl: categoryImage
        };

        try {
            const response = await fetch('/categories', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(formData)
            });

            const result = await response.json();

            if (response.ok && result.success) {
                showToast('success', 'Category added successfully!');
                form.reset();
                loadExistingCategories();
            } else {
                showToast('error', result.message || 'Failed to add category');
            }
        } catch (error) {
            console.error('Error adding category:', error);
            showToast('error', 'Server error. Please try again.');
        }
    });
}

/**
 * Load existing categories into the table.
 */
async function loadExistingCategories() {
    const tbody = document.getElementById('existingCategoriesBody');
    if (!tbody) return;

    try {
        const response = await fetch('/categories');
        if (!response.ok) {
            throw new Error('Failed to load categories');
        }

        const categories = await response.json();

        if (categories.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="6" class="text-center py-4">
                        <div class="empty-state small">
                            <i class="bi bi-folder text-muted mb-2"></i>
                            <span>No categories found. Add a new category above.</span>
                        </div>
                    </td>
                </tr>
            `;
            return;
        }

        let html = '';
        categories.forEach((category, index) => {
            const itemCount = category.itemCount || 0;
            const isActive = category.active !== false; // active defaults to true

            html += `
                <tr>
                    <td>${index + 1}</td>
                    <td>${category.name}</td>
                    <td>${category.description || '-'}</td>
                    <td>${itemCount} ${itemCount === 1 ? 'item' : 'items'}</td>
                    <td>
                        <span class="badge ${isActive ? 'bg-success' : 'bg-secondary'}">
                            ${isActive ? 'Active' : 'Inactive'}
                        </span>
                    </td>
                    <td>
                        <div class="btn-group btn-group-sm">
                            <button class="btn btn-outline-primary" onclick="editCategory(${category.categoryId})">
                                <i class="bi bi-pencil"></i> Edit
                            </button>
                            <button class="btn btn-outline-${isActive ? 'danger' : 'success'}"
                                    onclick="toggleCategory(${category.categoryId}, ${isActive})">
                                <i class="bi bi-${isActive ? 'eye-slash' : 'eye'}"></i>
                            </button>
                        </div>
                    </td>
                </tr>
            `;
        });

        tbody.innerHTML = html;

    } catch (error) {
        console.error('Error loading categories:', error);
        tbody.innerHTML = `
            <tr>
                <td colspan="6" class="text-center py-4">
                    <div class="alert alert-danger">
                        <i class="bi bi-exclamation-circle me-2"></i>
                        Failed to load categories. Please try again.
                    </div>
                </td>
            </tr>
        `;
    }
}

/**
 * Toggle category active/inactive status.
 */
function toggleCategory(categoryId, currentlyActive) {
    const newStatus = !currentlyActive;

    fetch(`/categories/${categoryId}/toggle`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify({ active: newStatus })
    })
    .then(response => response.json())
    .then(result => {
        if (result.success) {
            showToast('success', `Category ${newStatus ? 'activated' : 'deactivated'} successfully!`);
            loadExistingCategories();
        } else {
            showToast('error', result.message || 'Failed to toggle category status');
        }
    })
    .catch(error => {
        console.error('Error toggling category:', error);
        showToast('error', 'Server error. Please try again.');
    });
}

/**
 * Edit category - show form with pre-filled data.
 */
function editCategory(categoryId) {
    showToast('info', `Edit category ${categoryId} functionality coming soon`);
}

/**
 * Show toast notification.
 */
function showToast(type, message) {
    let toastContainer = document.getElementById('categoryToastContainer');
    if (!toastContainer) {
        const container = document.createElement('div');
        container.id = 'categoryToastContainer';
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
        toastContainer = document.getElementById('categoryToastContainer');
    }

    const toastEl = toastContainer.querySelector('.toast');
    if (toastEl) {
        const newToast = new bootstrap.Toast(toastEl);
        newToast.show();
    }
}