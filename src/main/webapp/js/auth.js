// Authentication JavaScript for Restaurant Order Management System
// Handles registration, login, logout, and API communication

/**
 * Register a new user.
 * Sends POST request to /auth?action=register (AuthController)
 */
async function registerUser(name, email, password, phone, address) {
    const formData = {
        name: name.trim(),
        email: email.trim().toLowerCase(),
        password: password,
        phone: phone,
        address: address,
        action: 'register'
    };

    const form = document.getElementById('registerForm');
    const submitBtn = form.querySelector('button[type="submit"]');
    const originalBtnText = submitBtn.textContent;
    submitBtn.textContent = 'Creating account...';
    submitBtn.disabled = true;

    try {
        const response = await fetch('/auth', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
            },
            body: new URLSearchParams(formData)
        });

        const text = await response.text();
        let result;
        try {
            result = JSON.parse(text);
            console.log("AUTH DEBUG - parsed result:", result);
        } catch (e) {
            console.error("AUTH DEBUG - JSON parse failed, raw text was:", text);
            showMessage('registerMessage', 'Server returned an unexpected response.', 'error');
            submitBtn.textContent = originalBtnText;
            submitBtn.disabled = false;
            return false;
        }

        if (response.ok && result.success) {
            showMessage('registerMessage', 'Registration successful! Redirecting...', 'success');
            window.loggedInUser = true;
            setTimeout(() => {
                window.location.href = 'login.html';
            }, 1500);
            return true;
        } else {
            showMessage('registerMessage', result.message || 'Registration failed', 'error');
            submitBtn.textContent = originalBtnText;
            submitBtn.disabled = false;
            return false;
        }
    } catch (error) {
        console.error('Registration error:', error);
        showMessage('registerMessage', 'Server error. Please try again.', 'error');
        submitBtn.textContent = originalBtnText;
        submitBtn.disabled = false;
        return false;
    }
}

/**
 * Log in the user via demo authentication.
 * Sends POST request to /demo-auth (DemoAuthController) - file-based ONLY.
 * Does NOT call AuthController, UserDAO, or any SQL/MySQL path.
 */
async function loginUser(email, password) {
    const formData = {
        email: email.trim(),
        password: password
    };

    const form = document.getElementById('loginForm');
    const submitBtn = form.querySelector('button[type="submit"]');
    const originalBtnText = submitBtn.textContent;
    submitBtn.textContent = 'Signing in...';
    submitBtn.disabled = true;

    try {
        const response = await fetch('/demo-auth', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
            },
            body: new URLSearchParams(formData)
        });

        const text = await response.text();
        let result;
        try {
            result = JSON.parse(text);
        } catch (e) {
            console.error("Login JSON parse failed, raw text was:", text);
            showMessage('loginMessage', 'Server returned an unexpected response.', 'error');
            submitBtn.textContent = originalBtnText;
            submitBtn.disabled = false;
            return false;
        }

        if (response.ok && result.success) {
            showMessage('loginMessage', 'Login successful!', 'success');
            setTimeout(() => {
                const urlParams = new URLSearchParams(window.location.search);
                const redirectParam = urlParams.get('redirect');
                window.location.href = redirectParam || (result.redirectUrl || 'index.html');
            }, 1000);
            window.loggedInUser = true;
            return true;
        } else {
            showMessage('loginMessage', result.message || 'Login failed', 'error');
            submitBtn.textContent = originalBtnText;
            submitBtn.disabled = false;
            return false;
        }
    } catch (error) {
        console.error('Login error:', error);
        showMessage('loginMessage', 'Server error. Please try again.', 'error');
        submitBtn.textContent = originalBtnText;
        submitBtn.disabled = false;
        return false;
    }
}

/**
 * Logout the user.
 * Sends POST request to /auth?action=logout (AuthController)
 */
async function logoutUser() {
    try {
        const response = await fetch('/auth?action=logout', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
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
    // Check session authentication status on page load (for homepage auto-detection)
    checkSessionStatusOnLoad();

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
            const phone = document.getElementById('phone').value;
            const address = document.getElementById('address').value;

            // Client-side validation before submitting
            if (password !== confirmPassword) {
                showMessage('registerMessage', 'Passwords do not match', 'error');
                return;
            }

            if (!/^[A-Za-z0-9+_.-]+@(.+)$/.test(email)) {
                showMessage('registerMessage', 'Invalid email format', 'error');
                return;
            }

            registerUser(name, email, password, phone, address);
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

    // Explore Menu click handler
    const exploreLinks = document.querySelectorAll('a[href="menu.html"]');
    exploreLinks.forEach(link => {
        link.addEventListener('click', function(e) {
            // Allow menu.html navigation
        });
    });
});

/**
 * Check session authentication status on page load.
 * Calls /demo-auth with no body to trigger session check via doGet.
 */
async function checkSessionStatusOnLoad() {
    try {
        const url = '/demo-auth';

        const response = await fetch(url, {method: 'GET'});
        const text = await response.text();
        let result;
        try {
            result = JSON.parse(text);
        } catch (e) {
            return; // not JSON, ignore
        }

        if (result && result.authenticated && result.user) {
            // User is authenticated - update the UI
            showAuthenticatedUser(result.user);
        }
    } catch (error) {
        console.error('Session check failed:', error);
    }
}

/**
 * Show authenticated user in the navbar/header.
 * Updates login/register links to show user name and logout/profile.
 */
function showAuthenticatedUser(user) {
    // Hide login/register links, show user name and profile
    const navLinks = document.querySelectorAll('.btn-nav-login, .nav-link.btn-nav-order');
    navLinks.forEach(link => {
        link.style.display = 'none';
    });

    // Show user greeting
    const userGreeting = document.getElementById('userGreeting');
    if (userGreeting) {
        userGreeting.innerHTML = `Hi, ${user.name || 'User'}`;
    }

    // Show profile/logout area
    const profileArea = document.getElementById('profileArea');
    if (profileArea) {
        profileArea.style.display = 'block';
    }

    // Show Explore Menu links
    const exploreLinks = document.querySelectorAll('a[href="menu.html"]');
    exploreLinks.forEach(link => {
        link.style.display = 'block';
    });
}