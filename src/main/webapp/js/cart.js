// Cart JavaScript for Restaurant Order Management System
// Handles cart operations: add, update, remove, clear, and totals calculation

document.addEventListener('DOMContentLoaded', function() {
    // State
    let cartCount = 0;

    /**
     * Load cart from session and display items.
     * Uses /cart servlet mapping (not /api/cart) per web.xml servlet config.
     */
    async function loadCart() {
        try {
            const response = await fetch('/demo/cart');
            if (!response.ok) {
                throw new Error('Failed to load cart');
            }

            const cartData = await response.json();
            renderCartItems(cartData.items || []);
            updateCartSummary(cartData.subtotal || 0, cartData.tax || 0, cartData.grandTotal || 0);
            cartCount = cartData.totalItems || 0;
            updateNavbarCount(cartCount);

        } catch (error) {
            console.error('Error loading cart:', error);
            showEmptyState();
        }
    }

    /**
     * Render cart items in the cart list.
     */
    function renderCartItems(items) {
        const cartList = document.getElementById('cartItems');
        const emptyCart = document.querySelector('.empty-cart');

        if (!cartList) return;

        if (items.length === 0) {
            if (emptyCart) {
                emptyCart.style.display = 'block';
            }
            if (cartList) {
                cartList.innerHTML = '';
            }
            return;
        }

        if (emptyCart) {
            emptyCart.style.display = 'none';
        }

        let html = '';
        items.forEach(item => {
            const quantity = item.quantity || 1;
            const totalPrice = (item.price * quantity).toFixed(2);

            html += `
                <div class="cart-item d-flex align-items-center mb-3" data-food-id="${item.foodItemId}">
                    <div class="cart-item-img me-3">
                        <img src="${item.imageUrl || 'https://via.placeholder.com/50x50/cccccc/666666?text=+'}"
                             alt="${item.foodName}" style="width: 50px; height: 50px; object-fit: cover;">
                    </div>
                    <div class="cart-item-details flex-grow-1">
                        <h6 class="cart-item-name">${item.foodName}</h6>
                        <p class="cart-item-price small">₹${item.price.toFixed(2)} each</p>
                    </div>
                    <div class="cart-item-quantity me-3">
                        <button class="btn btn-link p-0 decrease-quantity" data-food-id="${item.foodItemId}" title="Decrease">
                            <i class="bi bi-dash-sm"></i>
                        </button>
                        <span class="quantity-display">${quantity}</span>
                        <button class="btn btn-link p-0 increase-quantity" data-food-id="${item.foodItemId}" title="Increase">
                            <i class="bi bi-plus-sm"></i>
                        </button>
                    </div>
                    <button class="btn btn-link p-0 remove-item" data-food-id="${item.foodItemId}" title="Remove">
                        <i class="bi bi-x"></i>
                    </button>
                </div>
            `;
        });

        if (cartList) {
            cartList.innerHTML = html;

            // Add event listeners
            initCartEvents();
        }
    }

    /**
     * Initialize cart item event listeners.
     */
    function initCartEvents() {
        // Increase quantity
        document.querySelectorAll('.increase-quantity').forEach(btn => {
            btn.addEventListener('click', function() {
                const foodId = this.dataset.foodId;
                updateQuantity(foodId, parseInt(this.nextElementSibling.textContent) + 1);
            });
        });

        // Decrease quantity
        document.querySelectorAll('.decrease-quantity').forEach(btn => {
            btn.addEventListener('click', function() {
                const foodId = this.dataset.foodId;
                const quantity = parseInt(this.nextElementSibling.textContent);
                if (quantity > 1) {
                    updateQuantity(foodId, quantity - 1);
                }
            });
        });

        // Remove item
        document.querySelectorAll('.remove-item').forEach(btn => {
            btn.addEventListener('click', function() {
                const foodId = this.dataset.foodId;
                removeItem(foodId);
            });
        });
    }

    /**
     * Update cart item quantity.
     */
    async function updateQuantity(foodId, quantity) {
        try {
            const response = await fetch('/demo/cart/update', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({
                    foodItemId: foodId,
                    quantity: quantity
                })
            });

            const result = await response.json();

            if (response.ok && result.success) {
                loadCart();
                showToast('success', 'Cart updated successfully');
            } else {
                showToast('error', result.message || 'Failed to update cart');
            }
        } catch (error) {
            console.error('Error updating cart quantity:', error);
            showToast('error', 'Server error. Please try again.');
        }
    }

    /**
     * Remove item from cart.
     */
    async function removeItem(foodId) {
        try {
            const response = await fetch('/demo/cart/remove', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({
                    foodItemId: foodId
                })
            });

            const result = await response.json();

            if (response.ok && result.success) {
                loadCart();
                showToast('success', 'Item removed from cart');
            } else {
                showToast('error', result.message || 'Failed to remove item');
            }
        } catch (error) {
            console.error('Error removing item from cart:', error);
            showToast('error', 'Server error. Please try again.');
        }
    }

    /**
     * Clear entire cart.
     */
    async function clearCart() {
        if (!confirm('Are you sure you want to clear your cart?')) {
            return;
        }

        try {
            const response = await fetch('/demo/cart/clear', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                }
            });

            const result = await response.json();

            if (response.ok && result.success) {
                loadCart();
                showToast('success', 'Cart cleared successfully');
            } else {
                showToast('error', result.message || 'Failed to clear cart');
            }
        } catch (error) {
            console.error('Error clearing cart:', error);
            showToast('error', 'Server error. Please try again.');
        }
    }

    /**
     * Update cart summary (subtotal, tax, grand total).
     */
    function updateCartSummary(subtotal, tax, grandTotal) {
        const summarySubtotal = document.getElementById('summarySubtotal');
        const summaryTax = document.getElementById('summaryTax');
        const summaryGrandTotal = document.getElementById('summaryGrandTotal');

        if (summarySubtotal) summarySubtotal.textContent = `₹${subtotal.toFixed(2)}`;
        if (summaryTax) summaryTax.textContent = `₹${tax.toFixed(2)}`;
        if (summaryGrandTotal) summaryGrandTotal.textContent = `₹${grandTotal.toFixed(2)}`;
    }

    /**
     * Show empty state when cart is empty.
     */
    function showEmptyState() {
        const cartList = document.getElementById('cartItems');
        if (cartList) {
            cartList.innerHTML = `
                <div class="empty-cart text-center py-5">
                    <i class="bi bi-cart-empty fs-1 text-muted mb-3"></i>
                    <h5>Your cart is empty</h5>
                    <p class="text-muted">Explore our menu and add something delicious.</p>
                </div>
            `;
        }
    }

    /**
     * Update cart count in navbar.
     */
    function updateNavbarCount(count) {
        const cartCountElement = document.getElementById('cartCount');
        const cartModalCount = document.getElementById('cartModalCount');

        if (cartCountElement) cartCountElement.textContent = count;
        if (cartModalCount) cartModalCount.textContent = count;
    }

    /**
     * Show a toast notification.
     */
    function showToast(type, message) {
        const toastContainer = document.getElementById('toastContainer');
        if (!toastContainer) {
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
    loadCart();
});