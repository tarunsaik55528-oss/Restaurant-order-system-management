// Authentication JavaScript for Restaurant Order Management System
// Handles registration, login, logout, and API communication

/**
 * Register a new user.
 * Sends POST request to /api/auth/register
 */
async function registerUser(name, email, password) {
    const formData = {
        name: name.trim(),
        email: email.trim().toLowerCase(),
        password: password,
        confirmPassword: password // Will be validated on server
    };

    try {
        const response = await fetch('/api/auth/register', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify(formData)
        });

        const result = await response.json();

        if (response.ok && result.success) {
            showMessage('registerMessage', 'Registration successful! Logging in...', 'success');

            // Auto-login after successful registration
            setTimeout(() => {
                loginUser(email, password);
            }, 1500);
            return true;
        } else {
            showMessage('registerMessage', result.message || 'Registration failed', 'error');
            return false;
        }
    } catch (error) {
        console.error('Registration error:', error);
        showMessage('registerMessage', 'Server error. Please try again.', 'error');
        return false;
    }
}

/**
 * Login a user.
 * Sends POST request to /auth?action=login
 * Reads response.text() first to handle HTML error pages gracefully.
 */
async function loginUser(email, password) {
    const formData = {
        email: email.trim(),
        password: password
    };

    try {
        const response = await fetch('/auth?action=login', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify(formData)
        });

        // Safe response handling: read text first, then parse JSON
        const text = await response.text();
        let result;
        try {
            result = JSON.parse(text);
        } catch (e) {
            console.error("Invalid server response:", text);
            showMessage('loginMessage', 'Server returned an unexpected response.', 'error');
            return false;
        }

        if (response.ok && result.success) {
            // Store user info in session (handled by server via redirect)
            showMessage('loginMessage', 'Login successful!', 'success');

            // Redirect based on role
            setTimeout(() => {
                window.location.href = result.data?.redirectUrl || 'index.html';
            }, 1000);
            return true;
        } else {
            showMessage('loginMessage', result.message || 'Login failed', 'error');
            return false;
        }
    } catch (error) {
        console.error('Login error:', error);
        showMessage('loginMessage', 'Server error. Please try again.', 'error');
        return false;
    }
}

/**
 * Logout the user.
 * Sends POST request to /api/auth/logout
 */
async function logoutUser() {
    try {
        const response = await fetch('/api/auth/logout', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            }
        });

        const result = await response.json();

        if (response.ok && result.success) {
            showMessage('loginMessage', 'Logged out successfully', 'success');
            // Clear any local auth state
            localStorage.removeItem('authToken');
            // Redirect to login
            setTimeout(() => {
                window.location.href = 'login.html';
            }, 1000);
            return true;
        } else {
            showMessage('loginMessage', result.message || 'Logout failed', 'error');
            return false;
        }
    } catch (error) {
        console.error('Logout error:', error);
        // Even if API fails, clear session and redirect
        localStorage.removeItem('authToken');
        window.location.href = 'login.html';
        return false;
    }
}

/**
 * Show a message in the specified element.
 */
function showMessage(elementId, message, type) {
    const element = document.getElementById(elementId);
    if (element) {
        element.innerHTML = message;
        element.className = `alert alert-${type} alert-dismissible fade show`;
        // Auto-hide after 5 seconds for info messages
        if (type === 'success') {
            setTimeout(() => {
                element.style.display = 'none';
            }, 5000);
        }
    }
}

/**
 * Toggle password visibility.
 */
function togglePasswordVisibility(inputId, buttonId) {
    const input = document.getElementById(inputId);
    const button = document.getElementById(buttonId);

    if (input.type === 'password') {
        input.type = 'text';
        button.innerHTML = '<i class="bi bi-eye-slash"></i>';
    } else {
        input.type = 'password';
        button.innerHTML = '<i class="bi bi-eye"></i>';
    }
}

/**
 * Initialize form event listeners.
 */
document.addEventListener('DOMContentLoaded', function() {
    // Login form
    const loginForm = document.getElementById('loginForm');
    if (loginForm) {
        loginForm.addEventListener('submit', function(e) {
            e.preventDefault();
            const email = document.getElementById('email').value;
            const password = document.getElementById('password').value;
            loginUser(email, password);
        });

        // Toggle password visibility
        const togglePassword = document.getElementById('togglePassword');
        if (togglePassword) {
            togglePassword.addEventListener('click', function() {
                togglePasswordVisibility('password', 'togglePassword');
            });
        }
    }

    // Register form
    const registerForm = document.getElementById('registerForm');
    if (registerForm) {
        registerForm.addEventListener('submit', function(e) {
            e.preventDefault();
            const name = document.getElementById('name').value;
            const email = document.getElementById('email').value;
            const password = document.getElementById('password').value;
            const confirmPassword = document.getElementById('confirmPassword').value;

            // Client-side validation before submitting
            if (password !== confirmPassword) {
                showMessage('registerMessage', 'Passwords do not match', 'error');
                return;
            }

            if (!ValidationUtil.isValidEmail(email)) {
                showMessage('registerMessage', 'Invalid email format', 'error');
                return;
            }

            registerUser(name, email, password);
        });

        // Toggle password visibility
        const togglePassword = document.getElementById('togglePassword');
        const toggleConfirmPassword = document.getElementById('toggleConfirmPassword');
        if (togglePassword) {
            togglePassword.addEventListener('click', function() {
                togglePasswordVisibility('password', 'togglePassword');
            });
        }
        if (toggleConfirmPassword) {
            toggleConfirmPassword.addEventListener('click', function() {
                togglePasswordVisibility('confirmPassword', 'toggleConfirmPassword');
            });
        }
    }
});