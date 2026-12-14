/**
 * Interactions JavaScript for Hungry Hub
 * Handles 3D effects, scroll animations, mouse tracking, and touch events
 */

document.addEventListener('DOMContentLoaded', function() {
    init3DHero();
    initScrollAnimations();
    initReducedMotion();
});

/**
 * Initialize 3D Hero Interaction
 */
function init3DHero() {
    const plate = document.querySelector('.hero-3d-plate');
    if (!plate) return;

    // Check for reduced motion preference
    const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (prefersReducedMotion) return;

    // Initial state
    let targetX = 0;
    let targetY = 0;
    let currentX = 0;
    let currentY = 0;
    const friction = 0.08;

    /**
     * Mouse Move Interaction
     */
    document.addEventListener('mousemove', (e) => {
        // Calculate relative mouse position (-1 to 1)
        const x = (e.clientX / window.innerWidth - 0.5) * 2;
        const y = (e.clientY / window.innerHeight - 0.5) * 2;

        // Map to rotation degrees
        targetX = y * 15; // Up/Down tilt (max 15 deg)
        targetY = -x * 25; // Left/Right rotate (max 25 deg)
    });

    /**
     * Smooth Animation Loop
     */
    function animate() {
        // Interpolate values
        currentX += (targetX - currentX) * friction;
        currentY += (targetY - currentY) * friction;

        // Apply transform
        // Add default tilt (10deg) to X axis
        const rotateX = 10 + currentX;
        plate.style.transform = `perspective(1000px) rotateX(${rotateX}deg) rotateY(${currentY}deg)`;

        requestAnimationFrame(animate);
    }

    animate();

    /**
     * Click Interaction
     */
    plate.addEventListener('click', () => {
        plate.classList.add('clicked');

        // Pulse effect and return
        setTimeout(() => {
            plate.classList.remove('clicked');
        }, 300);
    });

    /**
     * Touch Interaction (Mobile Parallax)
     */
    plate.addEventListener('touchstart', (e) => {
        const touch = e.touches[0];
        const rect = plate.getBoundingClientRect();

        // Simulate mouse move effect on touch
        const x = (touch.clientX - rect.left) / rect.width - 0.5;
        const y = (touch.clientY - rect.top) / rect.height - 0.5;

        targetX = y * 20;
        targetY = -x * 30;
    });

    plate.addEventListener('touchend', () => {
        // Return to resting position
        targetX = 0;
        targetY = 0;
    });
}

/**
 * Initialize Scroll-based Animations
 */
function initScrollAnimations() {
    const plate = document.querySelector('.hero-3d-plate');
    const sections = document.querySelectorAll('section');

    window.addEventListener('scroll', () => {
        const scrollPercent = window.scrollY / (document.documentElement.scrollHeight - window.innerHeight);

        // Subtly rotate plate as user scrolls
        if (plate) {
            if (window.scrollY > 100) {
                plate.classList.add('scrolled');
            } else {
                plate.classList.remove('scrolled');
            }

            // vertical parallax move
            const moveY = window.scrollY * 0.1;
            plate.style.marginTop = `${moveY}px`;
        }

        // Reveal sections on scroll
        sections.forEach(section => {
            const rect = section.getBoundingClientRect();
            if (rect.top < window.innerHeight * 0.8) {
                section.classList.add('revealed');
            }
        });
    });
}

/**
 * Handle Reduced Motion
 */
function initReducedMotion() {
    const motionQuery = window.matchMedia('(prefers-reduced-motion: reduce)');

    function handleMotionChange() {
        if (motionQuery.matches) {
            console.log('Reduced motion enabled: disabling complex interactions');
            // Disable interactions if needed beyond CSS
        }
    }

    motionQuery.addEventListener('change', handleMotionChange);
    handleMotionChange();
}
