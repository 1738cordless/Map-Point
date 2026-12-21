package com.cordless.mappoint.ui.map

import org.json.JSONObject

/**
 * Lightweight bridge injected into the live MapGenie WebView:
 * - Keeps 100% of MapGenie's genuine map, genuine game icons, and genuine filter sidebar intact.
 * - Removes Login & Register buttons on the right panel while keeping the Features/Settings pull-out.
 * - Removes ads AND collapses the reserved empty ad block inside the filter sidebar.
 * - Removes MapGenie branding tags, upgrade prompts, and social links.
 * - Snapshots & restores MapGenie's localStorage (filters, hidden categories, Found items) via Android DataStore.
 * - Provides smooth gamepad panning, zooming, center-reticle click, and toggling MapGenie's real sidebar with X.
 */
object MapGenieBridge {

    const val JS_INTERFACE_NAME = "MapPointBridge"

    fun buildBootstrapScript(savedStorageJson: String): String {
        val quotedBackup = JSONObject.quote(savedStorageJson)
        return """
        (function() {
            // 1. Restore backed-up MapGenie localStorage keys if missing (preserves filters & Found items across relaunches)
            try {
                const backupRaw = $quotedBackup;
                if (backupRaw && backupRaw.length > 2) {
                    const backup = JSON.parse(backupRaw);
                    let restoredAny = false;
                    Object.keys(backup).forEach(k => {
                        if (window.localStorage.getItem(k) === null) {
                            window.localStorage.setItem(k, backup[k]);
                            restoredAny = true;
                        }
                    });
                    if (restoredAny && !window.__mapPointReloadedAfterRestore) {
                        window.__mapPointReloadedAfterRestore = true;
                        window.location.reload();
                        return;
                    }
                }
            } catch (e) {}

            if (window.__mapPointInitialized) return;
            window.__mapPointInitialized = true;

            // 2. Clean CSS overrides: remove ads + reserved ad space, Login/Register, MapGenie tags & socials
            const style = document.createElement('style');
            style.id = 'mappoint-clean-chrome';
            style.textContent = `
                /* Ads & reserved ad spacing blocks in sidebar and map */
                .ad-container, .ad-wrapper, .sidebar-ad, .ad-slot, .ad-unit, .ad-box,
                [class*="ad-banner"], [class*="ad-container"], [class*="ad-wrapper"],
                [class*="sidebar-ad"], [class*="nitro-ad"], [class*="vm-placement"],
                [id*="ad-"], [id*="nitro"], [id*="primis"], [id*="venatus"], [id*="google_ads"],
                iframe[src*="doubleclick"], iframe[src*="googlesyndication"], iframe[src*="primis"],
                ins.adsbygoogle, .primis-container, .cookie-banner, .fc-consent-root {
                    display: none !important;
                    height: 0 !important;
                    min-height: 0 !important;
                    max-height: 0 !important;
                    margin: 0 !important;
                    padding: 0 !important;
                    overflow: hidden !important;
                }

                /* Login & Register buttons (keep the rest of the right-side Settings/Features pull-out) */
                a[href*="/login"], a[href*="/register"], a[href*="/signup"],
                button[data-action="login"], button[data-action="register"],
                .login-btn, .register-btn, .auth-buttons, .user-auth-buttons {
                    display: none !important;
                }

                /* MapGenie branding tags, promo banners, app links & socials */
                a[href*="discord.gg"], a[href*="discord.com"],
                a[href*="twitter.com"], a[href*="x.com"],
                a[href*="youtube.com"], a[href*="reddit.com"],
                a[href*="patreon.com"], a[href*="instagram.com"],
                a[href*="facebook.com"], a[href*="tiktok.com"],
                a[href*="mapgenie.io/pro"], a[href*="/pro"],
                a[href*="apps.apple.com"], a[href*="play.google.com"],
                img[src*="mapgenie"], svg[class*="mapgenie"],
                .social-links, .socials, .social-icons, .social-bar,
                .pro-banner, .upgrade-banner, .mapgenie-brand, .mapgenie-logo,
                .sidebar-footer, .attribution-mapgenie {
                    display: none !important;
                    height: 0 !important;
                    margin: 0 !important;
                    padding: 0 !important;
                }

                body, html {
                    background-color: #0A0B0E !important;
                    overscroll-behavior: none !important;
                }
            `;
            document.head.appendChild(style);

            // 3. DOM cleanup pass for dynamically rendered Login/Register buttons, empty ad boxes, MapGenie tags & socials
            function cleanMapGenieChrome() {
                try {
                    const hideEl = (el) => {
                        if (!el || el.dataset.__mpHidden) return;
                        el.dataset.__mpHidden = '1';
                        el.style.setProperty('display', 'none', 'important');
                        el.style.setProperty('height', '0px', 'important');
                        el.style.setProperty('min-height', '0px', 'important');
                        el.style.setProperty('margin', '0px', 'important');
                        el.style.setProperty('padding', '0px', 'important');
                    };

                    // Hide exact Login / Register / Upgrade / MapGenie / Social links & buttons
                    const interactive = document.querySelectorAll('a, button');
                    interactive.forEach(el => {
                        const text = (el.textContent || '').trim().toLowerCase();
                        const href = (el.getAttribute('href') || '').toLowerCase();
                        const aria = (el.getAttribute('aria-label') || '').toLowerCase();

                        if (
                            text === 'login' || text === 'log in' || text === 'sign in' ||
                            text === 'register' || text === 'sign up' ||
                            text === 'upgrade to pro' || text === 'go pro' || text === 'remove ads' ||
                            text === 'mapgenie' || text === 'mapgenie.io' ||
                            href.includes('/login') || href.includes('/register') ||
                            href.includes('discord') || href.includes('twitter') || href.includes('x.com') ||
                            href.includes('youtube') || href.includes('reddit') || href.includes('patreon') ||
                            href.includes('instagram') || href.includes('facebook') || href.includes('tiktok') ||
                            aria.includes('discord') || aria.includes('twitter') || aria.includes('youtube')
                        ) {
                            hideEl(el);
                        }
                    });

                    // Collapse reserved empty ad blocks inside the sidebar so filter categories sit cleanly without dead space
                    const adCandidates = document.querySelectorAll(
                        '[class*="ad"], [id*="ad"], [class*="nitro"], [class*="primis"], [class*="venatus"], [class*="sponsor"]'
                    );
                    adCandidates.forEach(el => {
                        const cls = (el.className || '').toString().toLowerCase();
                        const id = (el.id || '').toLowerCase();
                        const isRealAd =
                            /(^|[-_ ])(ad|ads|advert|adslot|adbox|adunit|nitro|primis|venatus|sponsor)($|[-_ ])/.test(cls) ||
                            /(^|[-_ ])(ad|ads|advert|adslot|adbox|adunit|nitro|primis|venatus|sponsor)($|[-_ ])/.test(id);
                        if (isRealAd && !el.querySelector('.category-item, input[type="search"], canvas')) {
                            hideEl(el);
                            // Also collapse parent wrapper if it only held this ad
                            const parent = el.parentElement;
                            if (parent && parent.children.length === 1 && !parent.querySelector('.category-item, canvas')) {
                                hideEl(parent);
                            }
                        }
                    });

                    // Hide MapGenie wordmark/tags & small branding footers
                    document.querySelectorAll('img, span, div, p, footer').forEach(el => {
                        if (el.children.length > 2) return;
                        const txt = (el.textContent || '').trim().toLowerCase();
                        if (
                            txt === 'mapgenie' ||
                            txt === 'mapgenie.io' ||
                            txt.startsWith('© mapgenie') ||
                            txt.startsWith('powered by mapgenie') ||
                            txt === 'advertisement'
                        ) {
                            hideEl(el);
                        }
                    });
                } catch (e) {}
            }

            cleanMapGenieChrome();
            setTimeout(cleanMapGenieChrome, 600);
            setTimeout(cleanMapGenieChrome, 1800);
            setTimeout(cleanMapGenieChrome, 3500);

            let cleanTimer = null;
            const observer = new MutationObserver(() => {
                clearTimeout(cleanTimer);
                cleanTimer = setTimeout(cleanMapGenieChrome, 150);
            });
            observer.observe(document.documentElement, { childList: true, subtree: true });

            // 4. Persist MapGenie localStorage snapshot to Android DataStore whenever the user filters or marks items Found
            let syncTimer = null;
            function syncStorageToAndroid() {
                clearTimeout(syncTimer);
                syncTimer = setTimeout(() => {
                    try {
                        const dump = {};
                        for (let i = 0; i < window.localStorage.length; i++) {
                            const k = window.localStorage.key(i);
                            if (k) dump[k] = window.localStorage.getItem(k);
                        }
                        if (window.$JS_INTERFACE_NAME) {
                            window.$JS_INTERFACE_NAME.onStorageSnapshot(JSON.stringify(dump));
                            window.$JS_INTERFACE_NAME.onMapUrlChanged(window.location.href);
                        }
                    } catch (e) {}
                }, 400);
            }

            document.addEventListener('click', syncStorageToAndroid, true);
            document.addEventListener('change', syncStorageToAndroid, true);
            window.addEventListener('hashchange', syncStorageToAndroid);
            window.addEventListener('beforeunload', syncStorageToAndroid);

            // 5. Controller (Gamepad) helpers acting directly on MapGenie's real map & real sidebar
            window.__mapPointToggleSidebar = function() {
                try {
                    const selectors = [
                        '.sidebar-toggle',
                        '[class*="sidebar-toggle"]',
                        '[aria-label*="menu" i]',
                        '[aria-label*="filter" i]',
                        '.toggle-sidebar',
                        'button.menu-button'
                    ];
                    for (const sel of selectors) {
                        const btn = document.querySelector(sel);
                        if (btn) { btn.click(); return; }
                    }
                } catch (e) {}
            };

            window.__mapPointPan = function(dx, dy) {
                try {
                    if (window.map && typeof window.map.panBy === 'function') {
                        window.map.panBy([dx, dy], { duration: 0 });
                        return;
                    }
                    const canvas = document.querySelector('canvas.mapboxgl-canvas, canvas.maplibregl-canvas, .leaflet-container, canvas');
                    if (!canvas) return;
                    const rect = canvas.getBoundingClientRect();
                    const cx = rect.left + rect.width / 2;
                    const cy = rect.top + rect.height / 2;
                    canvas.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, clientX: cx, clientY: cy, buttons: 1 }));
                    canvas.dispatchEvent(new MouseEvent('mousemove', { bubbles: true, clientX: cx - dx, clientY: cy - dy, buttons: 1 }));
                    canvas.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, clientX: cx - dx, clientY: cy - dy, buttons: 0 }));
                } catch (e) {}
            };

            window.__mapPointZoom = function(delta) {
                try {
                    if (window.map && typeof window.map.getZoom === 'function' && typeof window.map.easeTo === 'function') {
                        window.map.easeTo({ zoom: window.map.getZoom() + delta, duration: 120 });
                        return;
                    }
                    const canvas = document.querySelector('canvas.mapboxgl-canvas, canvas.maplibregl-canvas, .leaflet-container, canvas');
                    if (!canvas) return;
                    const rect = canvas.getBoundingClientRect();
                    canvas.dispatchEvent(new WheelEvent('wheel', {
                        bubbles: true,
                        cancelable: true,
                        clientX: rect.left + rect.width / 2,
                        clientY: rect.top + rect.height / 2,
                        deltaY: delta > 0 ? -120 : 120
                    }));
                } catch (e) {}
            };

            window.__mapPointClickCenter = function() {
                try {
                    const cx = window.innerWidth / 2;
                    const cy = window.innerHeight / 2;
                    const target = document.elementFromPoint(cx, cy);
                    if (target) {
                        target.dispatchEvent(new MouseEvent('mousedown', { bubbles: true, clientX: cx, clientY: cy, buttons: 1 }));
                        target.dispatchEvent(new MouseEvent('mouseup', { bubbles: true, clientX: cx, clientY: cy, buttons: 0 }));
                        target.dispatchEvent(new MouseEvent('click', { bubbles: true, clientX: cx, clientY: cy }));
                    }
                } catch (e) {}
            };
        })();
        """.trimIndent()
    }
}
