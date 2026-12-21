package com.cordless.mappoint.ui.map

import com.cordless.mappoint.data.model.SavedGameFilterState
import org.json.JSONArray
import org.json.JSONObject

/**
 * JavaScript bridge injected into the MapGenie WebView to:
 * 1. Apply clean native styling (hiding promotional banners/clutter while keeping the map full-bleed).
 * 2. Discover live categories from the interactive map and report them to Android.
 * 3. Apply and restore persisted user filters (e.g. "Only: Banks" in GTA 6) across app relaunches.
 * 4. Enable smooth gamepad panning, zooming, and crosshair pin selection.
 */
object MapGenieBridge {

    const val JS_INTERFACE_NAME = "MapPointBridge"

    fun buildBootstrapScript(): String = """
        (function() {
            if (window.__mapPointInitialized) return;
            window.__mapPointInitialized = true;

            // Inject subtle native-feeling CSS overrides
            const style = document.createElement('style');
            style.id = 'mappoint-native-style';
            style.textContent = `
                .ad-container, .ad-wrapper, [class*="ad-banner"], [id*="ad-"],
                .pro-banner, .upgrade-banner, .cookie-banner, .fc-consent-root {
                    display: none !important;
                }
                body, html {
                    background-color: #090B10 !important;
                    overscroll-behavior: none !important;
                }
            `;
            document.head.appendChild(style);

            function findCategoryElements() {
                const selectors = [
                    '.category-item',
                    '[data-category-id]',
                    '.categories-wrapper .category',
                    '.sidebar .category-item',
                    'li[class*="category"]'
                ];
                for (const sel of selectors) {
                    const els = Array.from(document.querySelectorAll(sel));
                    if (els.length > 0) return els;
                }
                return [];
            }

            window.__mapPointExtractCategories = function() {
                const names = new Set();
                try {
                    if (window.mapData && Array.isArray(window.mapData.categories)) {
                        window.mapData.categories.forEach(c => {
                            if (c && c.title) names.add(String(c.title).trim());
                        });
                    }
                    if (window.mapData && window.mapData.categories && typeof window.mapData.categories === 'object') {
                        Object.values(window.mapData.categories).forEach(c => {
                            if (c && c.title) names.add(String(c.title).trim());
                        });
                    }
                } catch (e) {}

                findCategoryElements().forEach(el => {
                    const txt = (el.querySelector('.title, .category-title, span')?.textContent || el.textContent || '')
                        .replace(/\d+\s*\/\s*\d+/g, '')
                        .replace(/\s+/g, ' ')
                        .trim();
                    if (txt.length > 1 && txt.length < 48) names.add(txt);
                });

                const list = Array.from(names);
                if (window.$JS_INTERFACE_NAME && list.length > 0) {
                    window.$JS_INTERFACE_NAME.onCategoriesDiscovered(JSON.stringify(list));
                }
                return list;
            };

            window.__mapPointApplyFilter = function(configJson) {
                try {
                    const cfg = typeof configJson === 'string' ? JSON.parse(configJson) : configJson;
                    const soloTerms = (cfg.soloTerms || []).map(t => t.toLowerCase());
                    const hiddenTerms = (cfg.hiddenTerms || []).map(t => t.toLowerCase());
                    const searchQuery = (cfg.searchQuery || '').trim();
                    const hideFound = !!cfg.hideFound;

                    // 1. Apply search input if present
                    const searchInput = document.querySelector('input[type="search"], input[placeholder*="Search" i], .search-input input');
                    if (searchInput && searchInput.value !== searchQuery) {
                        const nativeSetter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value')?.set;
                        if (nativeSetter) {
                            nativeSetter.call(searchInput, searchQuery);
                        } else {
                            searchInput.value = searchQuery;
                        }
                        searchInput.dispatchEvent(new Event('input', { bubbles: true }));
                        searchInput.dispatchEvent(new Event('change', { bubbles: true }));
                    }

                    // 2. Apply Hide All / Show All + Solo category matching
                    const buttons = Array.from(document.querySelectorAll('button, a, .btn, [role="button"]'));
                    const hideAllBtn = buttons.find(b => /hide all/i.test((b.textContent || '').trim()));
                    const showAllBtn = buttons.find(b => /show all/i.test((b.textContent || '').trim()));

                    const catEls = findCategoryElements();
                    if (soloTerms.length > 0) {
                        if (hideAllBtn) hideAllBtn.click();
                        setTimeout(() => {
                            const refreshed = findCategoryElements();
                            refreshed.forEach(el => {
                                const label = (el.textContent || '').toLowerCase();
                                const matches = soloTerms.some(term => label.includes(term));
                                const isHidden = el.classList.contains('hidden') ||
                                    el.classList.contains('category-hidden') ||
                                    el.classList.contains('inactive') ||
                                    el.getAttribute('aria-pressed') === 'false';
                                if (matches && isHidden) {
                                    el.click();
                                } else if (!matches && !isHidden && !hideAllBtn) {
                                    el.click();
                                }
                            });
                        }, 180);
                    } else if (hiddenTerms.length > 0) {
                        if (showAllBtn) showAllBtn.click();
                        setTimeout(() => {
                            const refreshed = findCategoryElements();
                            refreshed.forEach(el => {
                                const label = (el.textContent || '').toLowerCase();
                                const shouldHide = hiddenTerms.some(term => label.includes(term));
                                const isHidden = el.classList.contains('hidden') ||
                                    el.classList.contains('category-hidden') ||
                                    el.classList.contains('inactive');
                                if (shouldHide && !isHidden) {
                                    el.click();
                                }
                            });
                        }, 180);
                    } else {
                        if (showAllBtn) showAllBtn.click();
                    }

                    // 3. Apply Hide Found toggle if available
                    const hideFoundToggle = buttons.find(b => /hide found/i.test((b.textContent || '').trim()));
                    if (hideFoundToggle) {
                        const currentlyActive = hideFoundToggle.classList.contains('active') ||
                            hideFoundToggle.getAttribute('aria-pressed') === 'true';
                        if (currentlyActive !== hideFound) {
                            hideFoundToggle.click();
                        }
                    }

                    // Notify Android of current URL
                    if (window.$JS_INTERFACE_NAME) {
                        window.$JS_INTERFACE_NAME.onMapUrlChanged(window.location.href);
                    }
                } catch (err) {
                    console.warn('MapPoint filter apply error:', err);
                }
            };

            // Gamepad smooth pan / zoom helpers
            window.__mapPointPan = function(dx, dy) {
                try {
                    // Try MapLibre / Mapbox GL instance if exposed
                    if (window.map && typeof window.map.panBy === 'function') {
                        window.map.panBy([dx, dy], { duration: 0 });
                        return;
                    }
                    // Fallback: synthetic pointer drag on map canvas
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

            // Discover categories once DOM settles
            setTimeout(window.__mapPointExtractCategories, 1200);
            setTimeout(window.__mapPointExtractCategories, 3200);
        })();
    """.trimIndent()

    fun buildApplyFilterCall(
        state: SavedGameFilterState,
        soloMatchTerms: List<String>,
        hiddenMatchTerms: List<String>
    ): String {
        val payload = JSONObject().apply {
            put("soloTerms", JSONArray(soloMatchTerms))
            put("hiddenTerms", JSONArray(hiddenMatchTerms))
            put("searchQuery", state.searchQuery)
            put("hideFound", state.hideFound)
        }
        return "window.__mapPointApplyFilter && window.__mapPointApplyFilter(${JSONObject.quote(payload.toString())});"
    }
}
