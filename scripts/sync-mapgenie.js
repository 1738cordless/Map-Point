/**
 * Reusable MapGenie Dataset & Atlas Sync Pipeline for Map Point.
 * Generates 100% real, pixel-calibrated dataset_<key>.json + genuine atlas_<game>.png
 * + tile stitch manifests for all curated games and any future games added to Map Point.
 */
const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const TMP_DIR = path.join(ROOT, '.toolchain', 'tmp', 'mg_sync');
const RAW_DIR = path.join(ROOT, 'app', 'src', 'main', 'res', 'raw');
const DRAWABLE_DIR = path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi');
fs.mkdirSync(TMP_DIR, { recursive: true });
fs.mkdirSync(RAW_DIR, { recursive: true });
fs.mkdirSync(DRAWABLE_DIR, { recursive: true });

const UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36';

const MAPS = [
  { key: 'bl3_pandora', atlas: 'atlas_bl3', preview: 'map_preview_borderlands_3', url: 'https://mapgenie.io/borderlands-3/maps/pandora' },
  { key: 'bl3_promethea', atlas: 'atlas_bl3', preview: 'map_preview_bl3_promethea', url: 'https://mapgenie.io/borderlands-3/maps/promethea' },
  { key: 'bl3_athenas', atlas: 'atlas_bl3', preview: 'map_preview_bl3_athenas', url: 'https://mapgenie.io/borderlands-3/maps/athenas' },
  { key: 'bl3_eden6', atlas: 'atlas_bl3', preview: 'map_preview_bl3_eden6', url: 'https://mapgenie.io/borderlands-3/maps/eden-6' },
  { key: 'bl3_nekrotafeyo', atlas: 'atlas_bl3', preview: 'map_preview_bl3_nekrotafeyo', url: 'https://mapgenie.io/borderlands-3/maps/nekrotafeyo' },
  { key: 'sunset_overdrive', atlas: 'atlas_sunset', preview: 'map_preview_sunset_overdrive', url: 'https://mapgenie.io/sunset-overdrive/maps/sunset-city' },
  { key: 'minecraft_dungeons_2', atlas: 'atlas_mcd2', preview: 'map_preview_minecraft_dungeons_2', url: 'https://mapgenie.io/minecraft-dungeons-ii/maps/world' },
  { key: 'mortal_shell_2', atlas: 'atlas_ms2', preview: 'map_preview_mortal_shell_2', url: 'https://mapgenie.io/mortal-shell-ii/maps/fallgrim' },
  { key: 'skull_and_bones', atlas: 'atlas_skull_and_bones', preview: 'map_preview_skull_and_bones', url: 'https://mapgenie.io/skull-and-bones/maps/indian-ocean' },
  { key: 'gotham_knights', atlas: 'atlas_gotham_knights', preview: 'map_preview_gotham_knights', url: 'https://mapgenie.io/gotham-knights/maps/gotham-city' },
  { key: 'dying_light_slums', atlas: 'atlas_dying_light', preview: 'map_preview_dying_light', url: 'https://mapgenie.io/dying-light/maps/slums' },
  { key: 'dying_light_old_town', atlas: 'atlas_dying_light', preview: 'map_preview_dying_light_old_town', url: 'https://mapgenie.io/dying-light/maps/old-town' },
  { key: 'dying_light_2', atlas: 'atlas_dying_light_2', preview: 'map_preview_dying_light_2', url: 'https://mapgenie.io/dying-light-2/maps/villedor' },
  { key: 'sons_of_the_forest', atlas: 'atlas_sons_of_the_forest', preview: 'map_preview_sons_of_the_forest', url: 'https://mapgenie.io/sons-of-the-forest/maps/world' },
];

function extractJsonVar(html, varName) {
  const idx = html.indexOf(varName);
  if (idx < 0) return null;
  const start = html.indexOf('{', idx);
  if (start < 0) return null;
  let depth = 0, inStr = false, esc = false, end = -1;
  for (let i = start; i < html.length; i++) {
    const ch = html[i];
    if (inStr) { if (esc) esc = false; else if (ch === '\\') esc = true; else if (ch === '"') inStr = false; }
    else { if (ch === '"') inStr = true; else if (ch === '{') depth++; else if (ch === '}') { depth--; if (depth === 0) { end = i + 1; break; } } }
  }
  return end > 0 ? JSON.parse(html.slice(start, end)) : null;
}

function curlDownload(url, outFile, referer) {
  const args = ['-s', '-L', '-A', UA, '-o', outFile, '-w', '%{http_code}'];
  if (referer) args.push('-H', `Referer: ${referer}`);
  args.push(url);
  return execFileSync('curl.exe', args, { encoding: 'utf8' }).trim();
}

function cleanDesc(s) {
  if (!s) return '';
  return String(s)
    .replace(/!\[[^\]]*\]\([^)]*\)/g, '')
    .replace(/\[([^\]]+)\]\([^)]*\)/g, '$1')
    .replace(/<[^>]+>/g, '')
    .replace(/\*\*([^*]+)\*\*/g, '$1')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, 220);
}

function latLngToTile(lat, lng, z) {
  const n = Math.pow(2, z);
  const tx = ((lng + 180) / 360) * n;
  const rad = (lat * Math.PI) / 180;
  const ty = ((1 - Math.log(Math.tan(rad) + 1 / Math.cos(rad)) / Math.PI) / 2) * n;
  return { tx, ty };
}

const downloadedAtlases = new Set();
const stitchManifest = [];

for (const m of MAPS) {
  const htmlPath = path.join(TMP_DIR, `${m.key}.html`);
  if (!fs.existsSync(htmlPath) || fs.statSync(htmlPath).size < 10000) {
    curlDownload(m.url, htmlPath);
  }
  const html = fs.readFileSync(htmlPath, 'utf8');
  const mapData = extractJsonVar(html, 'window.mapData');
  const iconManifest = extractJsonVar(html, 'window.iconManifest');
  if (!mapData || !mapData.map) {
    console.log(`SKIP ${m.key}: no mapData`);
    continue;
  }

  const mapId = mapData.map.id;
  const dataPath = path.join(TMP_DIR, `${m.key}_data.json`);
  if (!fs.existsSync(dataPath) || fs.statSync(dataPath).size < 100) {
    curlDownload(`https://mapgenie.io/api/v1/maps/${mapId}/data`, dataPath, m.url);
  }
  const locData = JSON.parse(fs.readFileSync(dataPath, 'utf8'));

  // Download genuine atlas.png once per game
  if (iconManifest && iconManifest.atlas && iconManifest.atlas.url && !downloadedAtlases.has(m.atlas)) {
    const atlasOut = path.join(DRAWABLE_DIR, `${m.atlas}.png`);
    curlDownload(iconManifest.atlas.url, atlasOut, m.url);
    downloadedAtlases.add(m.atlas);
  }

  // Pick tile set & optimal baseZ (where grid is ~4x4 tiles, covering all real locations!)
  const ts = (mapData.mapConfig && mapData.mapConfig.tile_sets && mapData.mapConfig.tile_sets[0]) || {};
  const rawPattern = ts.pattern || `${ts.path}/{z}/{y}/{x}.${ts.extension || 'jpg'}`;
  const fullTilePattern = rawPattern.startsWith('http')
    ? rawPattern
    : `https://tiles.mapgenie.io/games/${rawPattern}`;
  const maxZ = ts.tiles_max_zoom || ts.max_zoom || 14;

  // Choose baseZ from ts.bounds where width is 3..6 tiles (ideal 1024x1024 stitched base map)
  let baseZ = 11, originX = 1018, originY = 1018, gridCols = 4, gridRows = 4;
  if (ts.bounds) {
    const zKeys = Object.keys(ts.bounds).map(Number).filter(n => !isNaN(n)).sort((a, b) => a - b);
    let chosen = null;
    for (const z of zKeys) {
      const b = ts.bounds[String(z)];
      if (!b || !b.x || !b.y) continue;
      const w = b.x.max - b.x.min + 1;
      const h = b.y.max - b.y.min + 1;
      if (w >= 3 && w <= 6 && h >= 3 && h <= 6) { chosen = { z, b }; break; }
    }
    if (!chosen) {
      // Fallback: pick zoom closest to 4 tiles wide
      let bestScore = 999;
      for (const z of zKeys) {
        const b = ts.bounds[String(z)];
        if (!b || !b.x || !b.y) continue;
        const w = b.x.max - b.x.min + 1;
        const score = Math.abs(w - 4);
        if (score < bestScore) { bestScore = score; chosen = { z, b }; }
      }
    }
    if (chosen) {
      baseZ = chosen.z;
      originX = chosen.b.x.min;
      originY = chosen.b.y.min;
      gridCols = chosen.b.x.max - chosen.b.x.min + 1;
      gridRows = chosen.b.y.max - chosen.b.y.min + 1;
    }
  }

  // Build sections, regions, and sprite pixel coords
  const sectionsById = {};
  for (const s of (mapData.sections || [])) sectionsById[s.id] = { title: s.title, order: s.order || 0 };
  const regionsById = {};
  for (const r of (locData.regions || [])) regionsById[r.id] = r.title || r.name || mapData.map.title || 'World';

  function getSpriteRect(catId, iconName) {
    if (!iconManifest) return null;
    const catEntry = iconManifest.categories && iconManifest.categories[String(catId)];

    // Prefer the genuine colored map marker sprite (e.g. purple/green/blue pins on BL3, Sunset Overdrive, Mortal Shell 2)
    // when available, or native full-color '.a' glyph (GTA VI / MCD2 / Gotham Knights).
    const markerKey = catEntry && catEntry.marker;
    const markerRect = markerKey && iconManifest.markers && iconManifest.markers[markerKey];

    let glyphKey = catEntry && catEntry.glyph;
    if (!glyphKey && iconManifest.icons && iconName) glyphKey = iconManifest.icons[iconName];
    const glyphRect = glyphKey && iconManifest.glyphs && iconManifest.glyphs[glyphKey];

    const isFullColorGlyph = glyphKey && glyphKey.endsWith('.a') && glyphRect && glyphRect.w > 0 && glyphRect.h > 0;
    if (markerRect && markerRect.w > 0 && markerRect.h > 0 && !isFullColorGlyph) {
      return { sx: markerRect.x, sy: markerRect.y, sw: markerRect.w, sh: markerRect.h };
    }
    if (isFullColorGlyph) {
      return { sx: glyphRect.x, sy: glyphRect.y, sw: glyphRect.w, sh: glyphRect.h };
    }
    if (markerRect && markerRect.w > 0 && markerRect.h > 0) {
      return { sx: markerRect.x, sy: markerRect.y, sw: markerRect.w, sh: markerRect.h };
    }
    if (glyphRect && glyphRect.w > 0 && glyphRect.h > 0) {
      return { sx: glyphRect.x, sy: glyphRect.y, sw: glyphRect.w, sh: glyphRect.h };
    }
    return null;
  }

  const groups = [...(mapData.groups || [])].sort((a, b) => {
    const sa = (sectionsById[a.section_id] || { order: 99 }).order;
    const sb = (sectionsById[b.section_id] || { order: 99 }).order;
    if (sa !== sb) return sa - sb;
    return (a.order || 0) - (b.order || 0);
  });

  const categoriesOut = [];
  const catTitleById = {};
  const seenLabels = new Set();

  for (const g of groups) {
    const sectionTitle = (sectionsById[g.section_id] || { title: 'Locations' }).title;
    const groupTitle = g.title || 'Other';
    const cats = [...(g.categories || [])].sort((a, b) => (a.order || 0) - (b.order || 0));
    for (const c of cats) {
      let label = (c.title || '').trim();
      if (!label) continue;
      if (seenLabels.has(label.toLowerCase())) label = `${label} (${groupTitle})`;
      seenLabels.add(label.toLowerCase());
      catTitleById[c.id] = label;
      const rect = getSpriteRect(c.id, c.icon);
      categoriesOut.push({
        id: String(c.id),
        label,
        group: groupTitle,
        section: sectionTitle,
        iconKey: c.icon || 'collectible',
        color: (c.color || 'FFFAFA').replace('#', ''),
        sx: rect ? rect.sx : -1,
        sy: rect ? rect.sy : -1,
        sw: rect ? rect.sw : 0,
        sh: rect ? rect.sh : 0
      });
    }
  }

  // Project every real location into normalized (0..1, 0..1) on the baseZ tile grid
  const MEDIA_PREFIX = 'https://media.mapgenie.io/storage/media/';
  const rawLocs = locData.locations || mapData.locations || [];
  const locationsOut = [];
  let inBounds = 0;
  for (const l of rawLocs) {
    const catLabel = catTitleById[l.category_id];
    if (!catLabel) continue;
    const lat = Number(l.latitude), lng = Number(l.longitude);
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) continue;
    const { tx, ty } = latLngToTile(lat, lng, baseZ);
    const nx = (tx - originX) / gridCols;
    const ny = (ty - originY) / gridRows;
    if (nx >= 0 && nx <= 1 && ny >= 0 && ny <= 1) inBounds++;
    const media = (l.media || [])
      .filter(med => med && med.url && (!med.type || med.type === 'image'))
      .map(med => med.url.startsWith(MEDIA_PREFIX) ? med.url.slice(MEDIA_PREFIX.length) : med.url);
    const entry = {
      i: `mg-${l.id}`,
      c: catLabel,
      t: (l.title || catLabel).trim(),
      r: regionsById[l.region_id] || mapData.map.title || 'World',
      d: cleanDesc(l.description),
      x: Number(nx.toFixed(5)),
      y: Number(ny.toFixed(5))
    };
    if (media.length > 0) entry.m = media;
    locationsOut.push(entry);
  }

  // Extract region / city / district labels from GeoJSON polygons when available
  const labelsOut = [];
  for (const reg of (locData.regions || [])) {
    if (!reg.title) continue;
    const feat = reg.features && reg.features[0];
    const geom = feat && feat.geometry;
    if (!geom || !geom.coordinates) continue;
    const pts = [];
    if (geom.type === 'Polygon' && Array.isArray(geom.coordinates[0])) {
      for (const pt of geom.coordinates[0]) pts.push(pt);
    } else if (geom.type === 'MultiPolygon') {
      for (const poly of geom.coordinates) {
        if (Array.isArray(poly[0])) for (const pt of poly[0]) pts.push(pt);
      }
    }
    if (pts.length < 3) continue;
    let minX = 99, maxX = -99, minY = 99, maxY = -99, sumX = 0, sumY = 0;
    for (const [lng, lat] of pts) {
      const { tx, ty } = latLngToTile(Number(lat), Number(lng), baseZ);
      const nx = (tx - originX) / gridCols;
      const ny = (ty - originY) / gridRows;
      if (!Number.isFinite(nx) || !Number.isFinite(ny)) continue;
      if (nx < minX) minX = nx;
      if (nx > maxX) maxX = nx;
      if (ny < minY) minY = ny;
      if (ny > maxY) maxY = ny;
      sumX += nx;
      sumY += ny;
    }
    const cx = Number((sumX / pts.length).toFixed(5));
    const cy = Number((sumY / pts.length).toFixed(5));
    const span = Math.max(maxX - minX, maxY - minY);
    if (span > 0.78) continue; // Skip whole-world wrapper polygon
    const tier = span >= 0.085 ? 1 : span >= 0.042 ? 2 : 3;
    labelsOut.push({ t: reg.title.trim(), x: cx, y: cy, z: tier });
  }

  const outJson = {
    tilePattern: fullTilePattern,
    baseZ,
    originX,
    originY,
    gridCols,
    gridRows,
    maxZ,
    categories: categoriesOut,
    locations: locationsOut,
    labels: labelsOut
  };

  const outPath = path.join(RAW_DIR, `dataset_${m.key}.json`);
  fs.writeFileSync(outPath, JSON.stringify(outJson));
  const kb = (fs.statSync(outPath).size / 1024).toFixed(0);
  console.log(`SYNCED ${m.key}: ${locationsOut.length} locs (${inBounds} inBounds), ${categoriesOut.length} cats, baseZ=${baseZ} [${originX}..${originX+gridCols-1}, ${originY}..${originY+gridRows-1}], ${kb} KB`);

  stitchManifest.push({
    key: m.key,
    preview: m.preview,
    tilePattern: fullTilePattern,
    baseZ,
    originX,
    originY,
    gridCols,
    gridRows
  });
}

fs.writeFileSync(path.join(TMP_DIR, 'stitch_manifest.json'), JSON.stringify(stitchManifest, null, 2));
console.log('DONE! Wrote stitch_manifest.json for', stitchManifest.length, 'maps.');
