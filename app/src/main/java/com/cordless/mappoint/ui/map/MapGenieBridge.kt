package com.cordless.mappoint.ui.map

import org.json.JSONObject

/**
 * Lightweight bridge injected into the live MapGenie WebView:
 * - Keeps 100% of MapGenie's genuine map, genuine game icons, and genuine filter sidebar untouched.
 * - Hides distracting ad/upsell banners only.
 * - Snapshots & restores MapGenie's localStorage (filters, hidden categories, Found items) via Android DataStore
 *   so every filter & found selection persists reliably across app relaunches.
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

            // 2. Hide promotional ad/upsell banners only — never alter MapGenie's map, icons, or filter sidebar
            const style = document.createElement('style');
            style.id = 'mappoint-clean-chrome';
            style.textContent = `
                .ad-container, .ad-wrapper, [class*="ad-banner"], [id*="ad-"],
                .cookie-banner, .fc-consent-root {
                    display: none !important;
                }
                body, html {
                    background-color: #0A0B0E !important;
                    overscroll-behavior: none !important;
                }
            `;
            document.head.appendChild(style);

            // 3. Persist MapGenie localStorage snapshot to Android DataStore whenever the user filters or marks items Found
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

            // 4. Controller (Gamepad) helpers acting directly on MapGenie's real map & real sidebar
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
