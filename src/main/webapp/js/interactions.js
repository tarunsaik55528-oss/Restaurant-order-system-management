/**
 * Cinematic Interactions JavaScript for Hungry Hub
 * Handles 3D Hero Parallax, Exploded Burger Scroll & Pointer Physics
 */

document.addEventListener('DOMContentLoaded', function() {
    init3DHero();
    initExplodedBurger();
    initScrollAnimations();
});

/**
 * Initialize 3D Hero Burger Parallax
 * Targets ONLY #heroBurgerTilt (never the image or float wrapper).
 */
function init3DHero() {
    const tilt = document.getElementById('heroBurgerTilt');
    const stage = document.getElementById('heroBurgerStage');
    const hero = document.getElementById('hero');
    if (!tilt || !stage || !hero) return;

    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;

    // Mobile: reduced magnitude, otherwise full desktop magnitude.
    const isMobile = window.matchMedia('(max-width: 640px)').matches;
    const maxRotateY = isMobile ? 4 : 8;
    const maxRotateX = isMobile ? 3 : 6;

    let targetX = 0;
    let targetY = 0;
    let currentX = 0;
    let currentY = 0;
    const friction = 0.08;
    let rafId = null;

    function applyTransform() {
        tilt.style.transform =
            `perspective(1000px) rotateX(${currentX.toFixed(2)}deg) rotateY(${currentY.toFixed(2)}deg)`;
    }

    function animate() {
        currentX += (targetX - currentX) * friction;
        currentY += (targetY - currentY) * friction;
        applyTransform();
        if (Math.abs(targetX - currentX) > 0.05 || Math.abs(targetY - currentY) > 0.05) {
            rafId = requestAnimationFrame(animate);
        } else {
            currentX = targetX;
            currentY = targetY;
            applyTransform();
            rafId = null;
        }
    }

    function kick() {
        if (!rafId) rafId = requestAnimationFrame(animate);
    }

    document.addEventListener('mousemove', (e) => {
        // Only respond while pointer is over the hero section.
        const rect = hero.getBoundingClientRect();
        if (e.clientY < rect.top || e.clientY > rect.bottom) {
            resetTilt();
            return;
        }
        const x = (e.clientX / window.innerWidth - 0.5) * 2;
        const y = (e.clientY / window.innerHeight - 0.5) * 2;
        targetY = x * maxRotateY;
        targetX = -y * maxRotateX;
        kick();
    });

    function resetTilt() {
        targetX = 0;
        targetY = 0;
        kick();
    }

    hero.addEventListener('mouseleave', resetTilt);
    stage.addEventListener('mouseleave', resetTilt);
}

/**
 * Initialize 3D Exploded Burger Scroll & Touch Physics
 */
function initExplodedBurger() {
    const stage = document.getElementById('burgerStage');
    const assembly = document.getElementById('burgerAssembly');
    if (!stage || !assembly) return;

    const layers = assembly.querySelectorAll('.burger-layer');

    // Track pointer / touch drag for extra 3D rotation
    let isDragging = false;
    let startX = 0;
    let startY = 0;
    let rotX = 25;
    let rotY = -20;

    stage.addEventListener('pointerdown', (e) => {
        isDragging = true;
        startX = e.clientX;
        startY = e.clientY;
        stage.setPointerCapture(e.pointerId);
    });

    stage.addEventListener('pointermove', (e) => {
        if (!isDragging) return;
        const deltaX = e.clientX - startX;
        const deltaY = e.clientY - startY;
        rotY += deltaX * 0.5;
        rotX -= deltaY * 0.5;
        startX = e.clientX;
        startY = e.clientY;
        assembly.style.transform = `rotateX(${rotX}deg) rotateY(${rotY}deg)`;
    });

    stage.addEventListener('pointerup', (e) => {
        isDragging = false;
        try {
            stage.releasePointerCapture(e.pointerId);
        } catch (err) {}
    });

    // Scroll-driven explosion
    window.addEventListener('scroll', () => {
        const rect = stage.getBoundingClientRect();
        const windowHeight = window.innerHeight;

        // Calculate progress when stage is in viewport (-1 to 1 approx)
        const progress = (windowHeight - rect.top) / (windowHeight + rect.height);

        if (progress >= 0 && progress <= 1) {
            // Explode factor based on scroll position in viewport center
            const explosionFactor = (progress - 0.5) * 180; // range -90px to 90px per depth unit

            layers.forEach(layer => {
                const depth = parseFloat(layer.getAttribute('data-depth')) || 0;
                const translateY = depth * explosionFactor;

                // Keep transform rotation and add translation
                const currentTransform = assembly.style.transform || `rotateX(${rotX}deg) rotateY(${rotY}deg)`;
                layer.style.transform = `translateY(${translateY}px)`;
            });
        }
    });
}

/**
 * Scroll Reveal Animations
 */
function initScrollAnimations() {
    const observer = new IntersectionObserver((entries) => {
        entries.forEach(entry => {
            if (entry.isIntersecting) {
                entry.target.classList.add('revealed');
            }
        });
    }, { threshold: 0.1 });

    document.querySelectorAll('section').forEach(sec => {
        sec.style.opacity = '0';
        sec.style.transform = 'translateY(20px)';
        sec.style.transition = 'opacity 0.8s ease, transform 0.8s ease';
        observer.observe(sec);
    });

    // Add revealed class style dynamically
    const style = document.createElement('style');
    style.innerHTML = `
        section.revealed {
            opacity: 1 !important;
            transform: translateY(0) !important;
        }
    `;
    document.head.appendChild(style);
}
