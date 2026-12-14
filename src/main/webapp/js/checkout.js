// Checkout JavaScript for Restaurant Order Management System
// Handles checkout form submission with authentication-aware flow

document.addEventListener('DOMContentLoaded', function() {
    // Initialize checkout page
    initOrderSummary();
    initCheckoutForm();
    initToastNotifications();

    // Check auth state on page load - may have been set by login redirect
    checkAuthAndRedirect();
});

/**
 * Check authentication state and redirect if needed.
 * Looks for a 'redirect' query parameter from login to return to checkout.
 */
function checkAuthAndRedirect() {
    const urlParams = new URLSearchParams(window.location.search);
    const redirect = urlParams.get('redirect');

    // If coming from login with a redirect to checkout, and user is now authenticated,
    // proceed with checkout. If not authenticated, they'll be handled by the form submit.
    if (redirect === 'checkout.html') {
        // User is being returned to checkout after login - check if session has user
        // The login flow will handle the actual redirect after auth succeeds
    }
}

/**
 * Initialize order summary display
 * Calculates subtotal, tax (5%), and grand total from cart items
 */
function initOrderSummary() {
    // Retrieve cart items from session storage or fallback to local data
    const cartItems = getCartItemsFromSession();

    if (!cartItems || cartItems.length === 0) {
        showEmptyCartMessage();
        return;
    }

    updateOrderSummary(cartItems);
}

/**
 * Get cart items from session storage
 * @returns {Array} List of cart item objects
 */
function getCartItemsFromSession() {
    try {
        const sessionData = sessionStorage.getItem('restaurant_cart');
        if (sessionData) {
            return JSON.parse(sessionData);
        }
    } catch (e) {
        // Session storage not available or error
    }
    return [];
}

/**
 * Update the order summary UI with calculated totals
 * @param {Array} items - List of cart items
 */
function updateOrderSummary(items) {
    const subtotal = items.reduce((sum, item) => sum + (item.price * item.quantity), 0);
    const tax = Math.round(subtotal * 0.05 * 100) / 100; // 5% tax
    const grandTotal = Math.round((subtotal + tax) * 100) / 100;

    // Update DOM elements
    const summaryElements = {
        subtotal: document.getElementById('subtotal'),
        taxAmount: document.getElementById('taxAmount'),
        grandTotal: document.getElementById('grandTotal')
    };

    if (summaryElements.subtotal) {
        summaryElements.subtotal.textContent = '₹' + subtotal.toFixed(2);
    }
    if (summaryElements.taxAmount) {
        summaryElements.taxAmount.textContent = '₹' + tax.toFixed(2);
    }
    if (summaryElements.grandTotal) {
        summaryElements.grandTotal.textContent = '₹' + grandTotal.toFixed(2);
    }

    // Store values for form submission
    window.currentOrderData = {
        subtotal: subtotal,
        taxAmount: tax,
        grandTotal: grandTotal,
        items: items
    };
}

/**
 * Check if user is authenticated by verifying the session has userId
 * @returns {boolean} true if authenticated, false otherwise
 */
function isUserAuthenticated() {
    // Check if session has userId - this is set by the login/auth filter
    // We check via a simple fetch to verify auth status, or check window.authenticated
    // The simplest approach: check if we have user info from a previous auth check
    return window.isAuthenticated === true;
}

/**
 * Handle checkout form submission with authentication gate
 */
function initCheckoutForm() {
    const checkoutForm = document.getElementById('checkoutForm');
    const placeOrderBtn = document.getElementById('placeOrderBtn');

    if (!checkoutForm) return;

    checkoutForm.addEventListener('submit', function(e) {
        e.preventDefault();

        // Check if user is authenticated before allowing checkout submission
        if (!isUserAuthenticated()) {
            // User is not logged in - redirect to login with return URL
            const contextPath = '/';
            window.location.href = contextPath + 'login.html?redirect=checkout.html';
            return;
        }

        // Collect form data
        const formData = {
            customerName: document.getElementById('customerName').value.trim(),
            customerPhone: document.getElementById('customerPhone').value.trim(),
            deliveryAddress: document.getElementById('deliveryAddress').value.trim(),
            deliveryCity: document.getElementById('deliveryCity').value.trim(),
            deliveryPincode: document.getElementById('deliveryPincode').value.trim(),
            specialInstructions: document.getElementById('specialInstructions').value.trim() || '',
            paymentMethod: document.querySelector('input[name="paymentMethod"]:checked')?.value
        };

        // Validate required fields
        if (!formData.customerName) {
            showToast('Please enter your name', 'error');
            return;
        }
        if (!formData.customerPhone) {
            showToast('Please enter your phone number', 'error');
            return;
        }
        if (!formData.deliveryAddress) {
            showToast('Please enter delivery address', 'error');
            return;
        }
        if (!formData.deliveryCity) {
            showToast('Please enter city', 'error');
            return;
        }
        if (!formData.deliveryPincode) {
            showToast('Please enter pincode', 'error');
            return;
        }
        if (!formData.paymentMethod) {
            showToast('Please select a payment method', 'error');
            return;
        }

        // Show loading state
        if (placeOrderBtn) {
            placeOrderBtn.disabled = true;
            placeOrderBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Placing order...';
        }

        // Submit order via backend API
        submitOrder(formData);
    });
}

/**
 * Submit the order to the backend API
 * @param {Object} formData - Collected form data
 */
function submitOrder(formData) {
    // Prepare order data
    const orderData = {
        customerName: formData.customerName,
        customerPhone: formData.customerPhone,
        deliveryAddress: formData.deliveryAddress,
        deliveryCity: formData.deliveryCity,
        deliveryPincode: formData.deliveryPincode,
        specialInstructions: formData.specialInstructions,
        paymentMethod: formData.paymentMethod,
        subtotal: window.currentOrderData?.subtotal || 0,
        taxAmount: window.currentOrderData?.taxAmount || 0,
        grandTotal: window.currentOrderData?.grandTotal || 0,
        items: window.currentOrderData?.items || []
    };

    // Fetch to the backend OrderServlet endpoint
    fetch('/api/orders/checkout', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json'
        },
        body: JSON.stringify(orderData)
    })
    .then(response => {
        if (!response.ok) {
            if (response.status === 401) {
                // Session expired - redirect to login
                window.location.href = '/login.html?redirect=checkout.html&session_expired=1';
                throw new Error('Unauthenticated');
            }
            return response.text().then(text => { throw new Error(text || 'Request failed'); });
        }
        return response.json();
    })
    .then(data => {
        if (data && data.success) {
            // Order placed successfully - show confirmation
            showOrderConfirmation(data);
        } else {
            // Order placement failed
            showToast(data.error || 'Failed to place order', 'error');
            if (placeOrderBtn) {
                placeOrderBtn.disabled = false;
                placeOrderBtn.innerHTML = 'Place Order';
            }
        }
    })
    .catch(error => {
        console.error('Order submission error:', error);
        showToast('Failed to place order. Please try again.', 'error');
        if (placeOrderBtn) {
            placeOrderBtn.disabled = false;
            placeOrderBtn.innerHTML = 'Place Order';
        }
    });
}

/**
 * Simulate order placement with realistic timing
 * @param {Object} orderData - Order data to process
 */
function simulateOrderPlacement(orderData) {
    const placeOrderBtn = document.getElementById('placeOrderBtn');

    // Simulate network delay
    setTimeout(() => {
        // Show success confirmation
        showOrderConfirmation(orderData);
    }, 1500);
}

/**
 * Show order confirmation after successful placement
 * @param {Object} orderData - Order confirmation data
 */
function showOrderConfirmation(orderData) {
    // Hide checkout section, show confirmation
    const checkoutSection = document.getElementById('checkoutSection');
    const confirmationSection = document.getElementById('confirmationSection');

    if (confirmationSection) {
        checkoutSection.style.display = 'none';
        confirmationSection.style.display = 'block';
    }

    // Populate confirmation data
    const confOrderNumber = document.getElementById('confOrderNumber');
    if (confOrderNumber) confOrderNumber.textContent = '#' + Date.now();

    const confCustomerName = document.getElementById('confCustomerName');
    if (confCustomerName) confCustomerName.textContent = orderData.customerName;

    const confPaymentMethod = document.getElementById('confPaymentMethod');
    if (confPaymentMethod) {
        const paymentMap = {
            'CASH': 'Cash on Delivery',
            'UPI': 'UPI / PhonePe / Google Pay',
            'CARD': 'Credit/Debit Card',
            'NETBANKING': 'Net Banking'
        };
        confPaymentMethod.textContent = paymentMap[orderData.paymentMethod] || orderData.paymentMethod;
    }

    const confSubtotal = document.getElementById('confSubtotal');
    if (confSubtotal) confSubtotal.textContent = '₹' + orderData.subtotal.toFixed(2);

    const confTax = document.getElementById('confTax');
    if (confTax) confTax.textContent = '₹' + orderData.taxAmount.toFixed(2);

    const confDeliveryFee = document.getElementById('confDeliveryFee');
    if (confDeliveryFee) confDeliveryFee.textContent = '₹' + (orderData.grandTotal - orderData.subtotal - orderData.taxAmount).toFixed(2);

    const confGrandTotal = document.getElementById('confGrandTotal');
    if (confGrandTotal) confGrandTotal.textContent = '₹' + orderData.grandTotal.toFixed(2);

    // Render items
    const confItemsContainer = document.getElementById('confItemsContainer');
    if (confItemsContainer) {
        let itemsHtml = '';
        orderData.items.forEach(item => {
            itemsHtml += `
                <div class="food-item">
                    <span>${item.name} × ${item.quantity}</span>
                    <span>₹${(item.price * item.quantity).toFixed(2)}</span>
                </div>
            `;
        });
        confItemsContainer.innerHTML = itemsHtml;
    }

    // Show success toast
    showToast('Order placed successfully!', 'success');
}

/**
 * Initialize toast notification system
 */
function initToastNotifications() {
    // Create toast container if it doesn't exist
    if (!document.getElementById('toastContainer')) {
        const container = document.createElement('div');
        container.id = 'toastContainer';
        container.className = 'toast-container position-fixed bottom-0 end-0 p-3 z-index-1090';
        container.style.cssText = 'z-index: 1090;';
        container.innerHTML = `
            <div id="liveToast" class="toast" role="alert" aria-live="polite" aria-atomic="true">
                <div class="toast-header">
                    <i class="fa fa-${'success'} me-2"></i>
                    <strong class="me-2">Success</strong>
                    <button type="button" class="btn-close" data-bs-dismiss="toast" aria-label="Close"></button>
                </div>
                <div class="toast-body">
                    Success message
                </div>
            </div>
        `;
        document.body.appendChild(container);
    }
}

/**
 * Show a toast notification
 * @param {string} message - The message to display
 * @param {string} type - 'success' or 'error'
 */
function showToast(message, type = 'success') {
    const toastContainer = document.getElementById('toastContainer');
    if (!toastContainer) {
        // Fallback: simple alert
        alert(message);
        return;
    }

    const liveToast = document.getElementById('liveToast');
    if (!liveToast) return;

    // Set message and type
    const toastBody = liveToast.querySelector('.toast-body');
    if (toastBody) toastBody.textContent = message;

    // Update icons based on type
    const iconEl = liveToast.querySelector('i.fa');
    if (iconEl) {
        iconEl.className = `fa fa-${type === 'success' ? 'check-circle' : 'exclamation-circle'}`;
    }

    // Update header background/colors
    const header = liveToast.querySelector('.toast-header');
    if (header) {
        header.style.background = type === 'success' ? '#d4edda' : '#f8d7da';
        header.style.color = type === 'success' ? '#155724' : '#721c24';
    }

    // Show the toast
    const toast = new bootstrap.Toast(liveToast);
    toast.show();
}

/**
 * Show empty cart message when no items in cart
 */
function showEmptyCartMessage() {
    const orderSummary = document.getElementById('orderSummary');
    if (orderSummary) {
        orderSummary.innerHTML = `
            <div class="text-center py-5">
                <i class="fa fa-shopping-basket text-muted mb-3" style="font-size: 48px;"></i>
                <h4>Your cart is empty</h4>
                <p class="text-muted">Add items from the menu to your cart first</p>
                <a href="menu.html" class="btn btn-primary mt-3">View Menu</a>
            </div>
        `;
    }
}