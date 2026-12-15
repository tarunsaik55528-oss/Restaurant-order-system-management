// Menu JavaScript for Restaurant Order Management System
// Handles menu loading, search, category filtering, and cart operations

document.addEventListener('DOMContentLoaded', function() {
    console.log("MENU SCRIPT LOADED - DOMContentLoaded fired");
    // Cart count element
    const cartCountElement = document.getElementById('cartCount');
    const cartModalCount = document.getElementById('cartModalCount');

    // State
    let currentCategoryFilter = 'all';
    let searchTimeout = null;

    /**
     * Load categories from the server and populate the filter dropdown.
     */
    async function loadCategories() {
        console.log("MENU: requesting /demo/categories");
        try {
            const response = await fetch('/demo/categories');
            console.log("MENU: categories response status", response.status);
            if (!response.ok) {
                console.error('Failed to load categories');
                return;
            }
            const categories = await response.json();
            console.log("MENU: categories parsed", categories.length);

            const categoryFilter = document.getElementById('categoryFilter');
            if (!categoryFilter) {
                console.error("MENU: categoryFilter element not found!");
                return;
            }

            // Clear existing categories (keep "All" item)
            categoryFilter.innerHTML = '<li><a class="dropdown-item active" data-category="all">All Items</a></li>';

            // Add each category
            categories.forEach(category => {
                const listItem = document.createElement('li');
                const link = document.createElement('a');
                link.className = 'dropdown-item';
                link.dataset.category = category.id;
                link.textContent = category.name;
                link.addEventListener('click', function(e) {
                    e.preventDefault();
                    filterByCategory(category.id, category.name);
                    // Update active state
                    document.querySelectorAll('#categoryFilter .dropdown-item').forEach(el => {
                        el.classList.remove('active');
                    });
                    link.classList.add('active');
                });
                listItem.appendChild(link);
                categoryFilter.appendChild(listItem);
            });
        } catch (error) {
            console.error('Error loading categories:', error);
        }
    }

    /**
     * Load the menu from the server.
     */
    async function loadMenu() {
        console.log("MENU: loadMenu() called");
        console.log("MENU: requesting /demo/menu");
        showLoadingState();

        try {
            const url = new URL('/demo/menu', window.location.origin);
            console.log("MENU: fetch URL =", url.toString());
            const response = await fetch(url);

            console.log("MENU: response status", response.status);
            console.log("MENU: response type", response.headers.get("content-type"));

            if (!response.ok) {
                throw new Error('Failed to load menu: ' + response.status);
            }

            const menuItems = await response.json();
            console.log("MENU: parsed data", menuItems);
            console.log("MENU: item count", menuItems.length);
            console.log("MENU: calling displayMenuItems...");
            displayMenuItems(menuItems);
            console.log("MENU: displayMenuItems returned");

            // Update cart count from session - guard against missing elements
            try {
                updateCartCount();
            } catch (cartError) {
                console.warn("MENU: updateCartCount failed (non-fatal):", cartError);
            }

        } catch (error) {
            console.error("MENU LOAD FAILED", error);
            showErrorState(error.message);
        } finally {
            // Ensure loading state is cleared on any error
            const menuGrid = document.getElementById('menuItems');
            if (menuGrid) {
                const loadingState = menuGrid.querySelector('.spinner-border');
                if (loadingState) {
                    console.log("MENU: forcing loading state clear in finally");
                }
            }
        }
    }

    /**
     * Display menu items in the grid.
     */
    function displayMenuItems(items) {
        console.log("MENU: displayMenuItems called with", items.length, "items");
        const menuGrid = document.getElementById('menuItems');
        if (!menuGrid) {
            console.error("MENU: menuItems element NOT FOUND!");
            return;
        }
        console.log("MENU: menuGrid found, rendering...");

        if (items.length === 0) {
            menuGrid.innerHTML = `
                <div class="col-12 text-center py-5">
                    <div class="empty-state">
                        <i class="bi bi-file-text text-muted fs-1 mb-3"></i>
                        <h5>No items found</h5>
                        <p class="text-muted">No menu items match your criteria.</p>
                    </div>
                </div>
            `;
            return;
        }

        // Display items in grid
        let html = '';
        items.forEach(item => {
            const isAvailable = item.available === 'true' || item.available === true;
            const htmlClass = isAvailable ? '' : 'unavailable';

            html += `
                <div class="col ${htmlClass}">
                    <div class="card h-100">
                        <!-- Image -->
                        <div class="card-img-wrapper position-relative">
                            <img src="${item.image || 'images/placeholder-food.png'}"
                                 class="card-img-top" alt="${item.name}">
                            <%-- Availability badge --%>
                            ${!isAvailable ? '<div class="position-absolute top-0 start-0 m-2 bg-danger text-white rounded-pill px-2 py-1 small">Unavailable</div>' : ''}
                        </div>

                        <div class="card-body p-3">
                            <h5 class="card-title text-truncate" style="max-height: 3.2rem;">
                                ${item.name}
                            </h5>
                            <p class="card-text small text-truncate" style="max-height: 3.2rem;">
                                ${item.description || 'No description available'}
                            </p>
                            <div class="d-flex justify-content-between align-items-baseline">
                                <span class="price">₹${item.price}</span>
                            </div>
                            <%-- Add to Cart button --%>
                            <button class="btn btn-primary w-100 add-to-cart-btn"
                                    data-food-id="${item.id}"
                                    data-food-name="${item.name}"
                                    data-food-price="${item.price}"
                                    ${!isAvailable ? 'disabled' : ''}
                                    title="${!isAvailable ? 'Item is currently unavailable' : 'Add to cart'}">
                                <i class="bi bi-cart-plus me-1"></i> Add to Cart
                            </button>
                        </div>
                    </div>
                </div>
            `;
        });

        menuGrid.innerHTML = html;

        // Add event listeners to Add to Cart buttons
        initAddToCartButtons();

        // Update cart count
        updateCartCount();
    }

    /**
     * Initialize Add to Cart button event listeners.
     */
    function initAddToCartButtons() {
        const addBtns = document.querySelectorAll('.add-to-cart-btn');
        addBtns.forEach(btn => {
            btn.addEventListener('click', function(e) {
                e.stopPropagation(); // Prevent card click
                addToCart(this);
            });
        });
    }

    /**
     * Add item to cart via AJAX.
     */
    async function addToCart(button) {
        const foodId = button.dataset.foodId;
        const foodName = button.dataset.foodName;
        const foodPrice = parseFloat(button.dataset.foodPrice);

        try {
            const response = await fetch('/demo/cart/add', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({
                    foodItemId: foodId,
                    quantity: 1
                })
            });

            const result = await response.json();

            if (response.ok && result.success) {
                // Update cart count
                updateCartCount();

                // Show success feedback
                showToast('success', `${foodName} added to cart!`);

                // Update button state
                button.disabled = true;
                button.title = 'Item added to cart';

            } else {
                showToast('error', result.message || 'Failed to add item to cart');
            }
        } catch (error) {
            console.error('Error adding to cart:', error);
            showToast('error', 'Server error. Please try again.');
        }
    }

    /**
     * Filter menu by category.
     */
    async function filterByCategory(categoryId, categoryName) {
        currentCategoryFilter = categoryId === -1 ? 'all' : String(categoryId);

        showLoadingState();

        try {
            const url = new URL('/demo/menu', window.location.origin);
            if (categoryId && categoryId !== -1) {
                url.searchParams.set('category', categoryId);
            }

            const response = await fetch(url);

            if (!response.ok) {
                throw new Error('Failed to load category items');
            }

            const menuItems = await response.json();
            displayMenuItems(menuItems);
            updateCartCount();

            // Update filter UI
            const filterLinks = document.querySelectorAll('#categoryFilter .dropdown-item');
            filterLinks.forEach(el => {
                el.classList.remove('active');
                if (el.dataset.category === String(categoryId)) {
                    el.classList.add('active');
                }
            });

        } catch (error) {
            console.error('Error filtering by category:', error);
            showErrorState(error.message);
        } finally {
            // Ensure loading state is cleared
            const menuGrid = document.getElementById('menuItems');
            if (menuGrid) {
                const loadingState = menuGrid.querySelector('.spinner-border');
                if (loadingState) {
                    console.log("MENU: forcing loading state clear in finally (filter)");
                }
            }
        }
    }

    /**
     * Search the menu.
     */
    async function performSearch() {
        const searchInput = document.getElementById('searchInput');
        const keyword = searchInput.value.trim();

        if (keyword.length === 0) {
            // Reload full menu
            loadMenu();
            return;
        }

        clearTimeout(searchTimeout);
        searchTimeout = setTimeout(async () => {
            showLoadingState();

            try {
                const url = new URL('/demo/menu', window.location.origin);
                url.searchParams.set('search', keyword);

                const response = await fetch(url);

                if (!response.ok) {
                    throw new Error('Search failed');
                }

                const menuItems = await response.json();
                displayMenuItems(menuItems);
                updateCartCount();

            } catch (error) {
                console.error('Error searching menu:', error);
                showErrorState(error.message);
            } finally {
                // Ensure loading state is cleared
                const menuGrid = document.getElementById('menuItems');
                if (menuGrid) {
                    const loadingState = menuGrid.querySelector('.spinner-border');
                    if (loadingState) {
                        console.log("MENU: forcing loading state clear in finally (search)");
                    }
                }
            }
        }, 300); // 300ms debounce
    }

    /**
     * Update cart count display.
     */
    function updateCartCount() {
        try {
            fetch('/demo/cart')
                .then(response => response.json())
                .then(data => {
                    const count = data.totalItems || 0;
                    if (cartCountElement) {
                        cartCountElement.textContent = count;
                    }
                    if (cartModalCount) {
                        cartModalCount.textContent = count;
                    }
                })
                .catch(err => {
                    console.error('Error updating cart count:', err);
                });
        } catch (error) {
            console.error('Error updating cart count:', error);
        }
    }

    /**
     * Show loading state in the menu grid.
     */
    function showLoadingState() {
        const menuGrid = document.getElementById('menuItems');
        if (menuGrid) {
            menuGrid.innerHTML = `
                <div class="col-12 text-center py-5">
                    <div class="empty-state">
                        <div class="spinner-border text-primary" role="status">
                            <span class="visually-hidden">Loading...</span>
                        </div>
                        <h5>Loading menu...</h5>
                    </div>
                </div>
            `;
        }
    }

    /**
     * Show error state.
     */
    function showErrorState(message) {
        const menuGrid = document.getElementById('menuItems');
        if (menuGrid) {
            menuGrid.innerHTML = `
                <div class="col-12 text-center py-5">
                    <div class="alert alert-danger">
                        <i class="bi bi-exclamation-triangle me-2"></i>
                        <strong>Error:</strong> ${message}
                    </div>
                    <button class="btn btn-primary mt-2" onclick="loadMenu()">Try Again</button>
                </div>
            `;
        }
    }

    /**
     * Show a toast notification.
     */
    function showToast(type, message) {
        const toastContainer = document.getElementById('toastContainer');
        if (!toastContainer) {
            // Create toast container if it doesn't exist
            const container = document.createElement('div');
            container.id = 'toastContainer';
            container.innerHTML = `
                <div class="toast" role="alert" aria-live="assertive" aria-atomic="true">
                    <div class="toast-header">
                        <i class="bi ${type === 'success' ? 'bi-check-circle' : 'bi-exclamation-circle'} me-2"></i>
                        <strong class="me-auto">Restaurant OS</strong>
                        <button type="button" class="btn-close" data-bs-dismiss="toast" aria-label="Close"></button>
                    </div>
                    <div class="toast-body">
                        ${message}
                    </div>
                </div>
            `;
            document.body.appendChild(container);
        }

        const toastEl = document.querySelector('.toast');
        if (toastEl) {
            const newToast = new bootstrap.Toast(toastEl);
            newToast.show();
        }
    }

    // Initialize
    console.log("MENU: script loaded, DOMContentLoaded");
    loadCategories();
    loadMenu();

    // Event listeners
    const searchInput = document.getElementById('searchInput');
    if (searchInput) {
        searchInput.addEventListener('keypress', function(e) {
            if (e.key === 'Enter') {
                performSearch();
            }
        });
        searchInput.addEventListener('input', performSearch);
    }

    const searchBtn = document.getElementById('searchBtn');
    if (searchBtn) {
        searchBtn.addEventListener('click', performSearch);
    }
});