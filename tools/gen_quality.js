// La Papeterie - PersoManager : nouvelles tenues (recoloration) et niveaux de qualité des vêtements et des cheveux.
// Usage : node tools/gen_quality.js   (depuis le dossier du mod ; lib.js vient de LaPapeterie-Qualite/tools/scratch)
'use strict';
const fs = require('fs');
{ const w = fs.writeFileSync; fs.writeFileSync = (...a) => { for (let i = 0; ; i++) try { return w(...a); } catch (e) { if (i > 40) throw e; const t = Date.now(); while (Date.now() - t < 150); } }; }
const path = require('path');
const L = require(path.resolve(__dirname, '../../LaPapeterie-Qualite-main/tools/scratch/lib.js'));
const {fbm, hash} = L;
const RC = require('./realistic_clothes');

const RES = path.resolve(__dirname, '../src/main/resources');
const A = path.join(RES, 'assets/persomanager');
const Q = path.join(RES, 'lapapeterie_quality');
// niveau : taille d'un vêtement (64 de base) ; jamais sous 32
// Ultra n'existe plus : le 512 est réservé au Réaliste, redessiné de zéro ; Haute et Très haute en sont des réductions.
const LEVELS = {low: 32, medium: 64, high: 128, very_high: 256, realistic: 512};
// icônes (atlas des blocs) : 256 au plus, une icône s'affiche ~32 px
const ICON_LEVELS = {...LEVELS, realistic: 256}; // icônes d'items : 256 au plus
const P = require('./pm512');
{ // Windows bloque parfois un fichier un instant (antivirus, indexation) : on réessaie
    const w = L.writePng;
    L.writePng = (...a) => { for (let t = 0; ; t++) try { return w(...a); } catch (err) { if (t > 20) throw err; Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, 200); } };
}

const lum = (r, g, b) => 0.299 * r + 0.587 * g + 0.114 * b;
const hex = c => [parseInt(c.slice(0, 2), 16), parseInt(c.slice(2, 4), 16), parseInt(c.slice(4, 6), 16)];
const toHex = c => c.map(v => Math.max(0, Math.min(255, Math.round(v))).toString(16).padStart(2, '0')).join('').toUpperCase();

// ------------------------------------------------------------------ nouvelles tenues
// id, modèle, couleur visée, nom, sexe (le modèle donne la forme, les détails gardent leur teinte)
const NEW = [
    ['sweat_vert', 'sweat_gris', '3E6B48', 'Sweat vert sapin'],
    ['sweat_bleu_ciel', 'sweat_gris', '8DB6DA', 'Sweat bleu ciel'],
    ['tshirt_rouge', 'tshirt_noir', 'B02A2A', 'T-shirt rouge'],
    ['tshirt_jaune', 'tshirt_noir', 'E0B53A', 'T-shirt moutarde'],
    ['polo_bordeaux', 'polo_vert', '6E1F2B', 'Polo bordeaux'],
    ['doudoune_bleue', 'doudoune_rouge', '2C4E8A', 'Doudoune bleue'],
    ['manteau_gris', 'manteau_camel', '5C5F66', 'Manteau gris anthracite'],
    ['robe_bleue', 'robe_rouge', '27427A', 'Robe bleu nuit', 'F'],
    ['robe_verte', 'robe_rouge', '2F6B4F', 'Robe émeraude', 'F'],
    ['chino_marine', 'chino_beige', '263247', 'Chino bleu marine'],
    ['chino_olive', 'chino_beige', '5D6236', 'Chino olive'],
    ['jogging_bleu', 'jogging_gris', '2D3F73', 'Jogging bleu'],
    ['jupe_noire', 'jupe_rouge', '222226', 'Jupe noire', 'F'],
    ['bonnet_jaune', 'bonnet_gris', 'D9A92E', 'Bonnet jaune'],
    ['casquette_verte', 'casquette_rouge', '3B6B3A', 'Casquette verte'],
    ['casquette_beige', 'casquette_rouge', 'C9B48E', 'Casquette beige'],
    // marques (fictives) : [id, modèle, couleur ou null, nom, sexe, marque, couleur du logo]
    ['polo_lezard_jaune', 'polo_lezard_blanc', 'E8C547', 'Polo Le Lézard jaune', '', 'Le Lézard'],
    ['polo_lezard_noir', 'polo_lezard_marine', '1E1E22', 'Polo Le Lézard noir', '', 'Le Lézard'],
    ['tshirt_lezard', 'tshirt_blanc', null, 'T-shirt Le Lézard blanc', '', 'Le Lézard', '2E9E4F'],
    ['casquette_lezard', 'casquette_noire', 'F2F2F2', 'Casquette Le Lézard', '', 'Le Lézard', '2E9E4F'],
    ['sweat_felin', 'sweat_noir', null, 'Sweat à capuche Félin', '', 'Félin', 'F2F2F2'],
    ['tshirt_felin', 'tshirt_rouge', null, 'T-shirt Félin rouge', '', 'Félin', 'F2F2F2'],
    ['jogging_felin', 'jogging_noir', null, 'Jogging Félin', '', 'Félin', 'F2F2F2'],
    ['baskets_felin', 'baskets_blanches', null, 'Baskets Félin', '', 'Félin', 'C0392B'],
    ['sweat_comete', 'sweat_gris', '2B3A67', 'Sweat Comète bleu nuit', '', 'Comète', 'F2C200'],
    ['tshirt_comete', 'tshirt_noir', 'F2F2F2', 'T-shirt Comète', '', 'Comète', '2B3A67'],
    ['casquette_comete', 'casquette_noire', '2B3A67', 'Casquette Comète', '', 'Comète', 'F2C200'],
    ['doudoune_nordik_noire', 'doudoune_noire', null, 'Doudoune noire Nordik', '', 'Nordik', 'E8E8E8'],
    ['veste_survet_volta_rouge', 'veste_survet_volta', 'A8262B', 'Veste de survêtement Volta rouge', '', 'Volta'],
    ['baskets_volta_noires', 'baskets_volta', '1E1E22', 'Baskets Volta noires', '', 'Volta'],
    ['sweat_rivage', 'sweat_gris', 'D9CBB0', 'Sweat Rivage sable', '', 'Rivage', '3E6A8A'],
    ['tshirt_rivage', 'tshirt_blanc', null, 'T-shirt Rivage', '', 'Rivage', '3E6A8A'],
    ['jogging_volta_noir', 'jogging_noir', null, 'Jogging Volta noir', '', 'Volta', 'F2C200'],
    ['casquette_felin', 'casquette_noire', null, 'Casquette Félin', '', 'Félin', 'F2F2F2'],
    ['bonnet_nordik_marine', 'bonnet_gris', '1E2A44', 'Bonnet Nordik', '', 'Nordik', 'E8E8E8'],
    ['sweat_lezard', 'sweat_gris', '2E4A3A', 'Sweat Le Lézard vert', '', 'Le Lézard', 'F2F2F2'],
    // tenue tournesol : robe jaune vif, cœur brun
    ['robe_tournesol', 'robe_rouge', 'F4E8C4', 'Robe tournesol', 'F'],
    ['bob_tournesol', 'bonnet_gris', 'F4E8C4', 'Bonnet tournesol'],
    ['pantalon_tournesol', 'chino_beige', 'F4E8C4', 'Pantalon tournesol', 'F'],
    // crop tops : haut coupé au-dessus du nombril (8e champ : crop)
    ['crop_top_blanc', 'tshirt_blanc', null, 'Crop top blanc', 'F', '', '', true],
    ['crop_top_noir', 'tshirt_noir', null, 'Crop top noir', 'F', '', '', true],
    ['crop_top_rose', 'tshirt_blanc', 'E89AB8', 'Crop top rose', 'F', '', '', true],
    ['crop_top_tournesol', 'tshirt_blanc', 'F4E8C4', 'Crop top tournesol', 'F', '', '', true],
    ['crop_top_volta', 'tshirt_noir', null, 'Crop top Volta', 'F', 'Volta', 'F2C200', true],
    // inspirés des photos : ensembles tech fleece et sweats streetwear à bandes
    ['veste_tech_rose', 'sweat_noir', 'E88AB8', 'Veste tech fleece rose', '', 'Volta', '17171A'],
    ['veste_tech_noire', 'sweat_noir', '1E1E22', 'Veste tech fleece noire', '', 'Volta', 'D0D0D0'],
    ['veste_tech_grise', 'sweat_noir', '8A8E94', 'Veste tech fleece grise', '', 'Volta', '17171A'],
    ['jogging_tech_rose', 'jogging_gris', 'E88AB8', 'Jogging tech fleece rose', '', 'Volta', '17171A'],
    ['jogging_tech_noir', 'jogging_gris', '1E1E22', 'Jogging tech fleece noir', '', 'Volta', 'D0D0D0'],
    ['jogging_tech_gris', 'jogging_gris', '8A8E94', 'Jogging tech fleece gris', '', 'Volta', '17171A'],
    ['sweat_bandes_marine', 'sweat_gris', '23313F', 'Sweat à bandes marine'],
    ['sweat_bandes_noir', 'sweat_gris', '1C1C1E', 'Sweat à bandes noir'],
    // ensembles de marque (survêtements) : Adidos = 3 bandes, Le Lézard = liseré, Volta = bande large
    ['veste_adidos_noir', 'sweat_noir', '1E1E22', 'Veste Adidos noire', '', 'Adidos', 'F2F2F2'],
    ['jogging_adidos_noir', 'jogging_gris', '1E1E22', 'Jogging Adidos noir', '', 'Adidos', 'F2F2F2'],
    ['baskets_adidos_blanches', 'baskets_blanches', 'F2F2F2', 'Baskets Adidos blanches', '', 'Adidos', '1E1E22'],
    ['veste_lezard_vert', 'sweat_noir', '2F6B3F', 'Veste de survêtement Le Lézard verte', '', 'Le Lézard'],
    ['jogging_lezard_vert', 'jogging_gris', '2F6B3F', 'Jogging Le Lézard vert', '', 'Le Lézard'],
    ['veste_volta_noir', 'sweat_noir', '1E1E22', 'Veste de survêtement Volta noire', '', 'Volta', 'F2F2F2'],
    ['jogging_volta_ens_noir', 'jogging_gris', '1E1E22', 'Jogging Volta à bande noir', '', 'Volta', 'F2F2F2'],
];

// ------------------------------------------------------------------ déclinaisons en couleurs : un modèle x les 16 teintures
// [couleur, teinture, nom fr (masculin, féminin)]
const PALETTE = [
    ['blanc', 'F2F2F2', 'white', 'blanc', 'blanche'], ['gris_clair', 'B8BBC0', 'light_gray', 'gris clair', 'gris clair'], ['gris', '6E7278', 'gray', 'gris', 'grise'],
    ['noir', '1E1E22', 'black', 'noir', 'noire'], ['marron', '6B4A33', 'brown', 'marron', 'marron'], ['rouge', 'B02A2A', 'red', 'rouge', 'rouge'],
    ['orange', 'E07A2A', 'orange', 'orange', 'orange'], ['jaune', 'E0B53A', 'yellow', 'jaune', 'jaune'], ['vert_pomme', '7FBF4A', 'lime', 'vert pomme', 'vert pomme'],
    ['vert', '2F6B3F', 'green', 'vert', 'verte'], ['turquoise', '2A8C8C', 'cyan', 'turquoise', 'turquoise'], ['bleu_ciel', '8DB6DA', 'light_blue', 'bleu ciel', 'bleu ciel'],
    ['bleu', '2C4E8A', 'blue', 'bleu', 'bleue'], ['violet', '6A3D8F', 'purple', 'violet', 'violette'], ['fuchsia', 'C2408F', 'magenta', 'fuchsia', 'fuchsia'], ['rose', 'E89AB8', 'pink', 'rose', 'rose'],
];
// [modèle, préfixe d'id, nom, féminin ?, sexe, coupé]
const RANGE = [
    ['tshirt_blanc', 'tshirt', 'T-shirt'], ['sweat_gris', 'sweat', 'Sweat à capuche'], ['veste_tech_rose', 'veste_tech', 'Veste tech fleece', true],
    ['jogging_tech_rose', 'jogging_tech', 'Jogging tech fleece'], ['sweat_bandes_marine', 'sweat_bandes', 'Sweat à bandes'], ['polo_vert', 'polo', 'Polo'],
    ['chemise_blanche', 'chemise', 'Chemise', true], ['chino_beige', 'chino', 'Chino'], ['jogging_gris', 'jogging', 'Jogging'],
    ['casquette_noire', 'casquette', 'Casquette', true], ['bonnet_gris', 'bonnet', 'Bonnet'], ['baskets_blanches', 'baskets', 'Baskets', true],
    ['doudoune_rouge', 'doudoune', 'Doudoune', true], ['debardeur_blanc', 'debardeur', 'Débardeur'],
    ['crop_top_blanc', 'crop_top', 'Crop top', false, 'F'], ['robe_rouge', 'robe', 'Robe', true, 'F'], ['jupe_rouge', 'jupe', 'Jupe', true, 'F'],
    ['pull_col_roule', 'pull', 'Pull col roulé'], ['manteau_camel', 'manteau', 'Manteau'], ['cardigan_rivage', 'cardigan', 'Cardigan'],
    ['veste_survet_volta', 'veste_survet', 'Veste de survêtement', true, '', 'Volta'], ['polo_lezard_blanc', 'polo_lezard', 'Polo Le Lézard', false, '', 'Le Lézard'],
    ['cargo_kaki', 'cargo', 'Cargo'], ['short_jean', 'short', 'Short'], ['legging_noir', 'legging', 'Legging', false, 'F'],
    ['baskets_montantes', 'baskets_montantes', 'Baskets montantes', true], ['bob_beige', 'bob', 'Bob'], ['beret_noir', 'beret', 'Béret'],
    ['veste_adidos_noir', 'veste_adidos', 'Veste Adidos', true, '', 'Adidos'], ['jogging_adidos_noir', 'jogging_adidos', 'Jogging Adidos', false, '', 'Adidos'],
    ['baskets_adidos_blanches', 'baskets_adidos', 'Baskets Adidos', true, '', 'Adidos'],
    ['veste_lezard_vert', 'veste_lezard', 'Veste de survêtement Le Lézard', true, '', 'Le Lézard'], ['jogging_lezard_vert', 'jogging_lezard', 'Jogging Le Lézard', false, '', 'Le Lézard'],
    ['veste_volta_noir', 'veste_volta', 'Veste de survêtement Volta', true, '', 'Volta'], ['jogging_volta_ens_noir', 'jogging_volta_ens', 'Jogging Volta à bande', false, '', 'Volta'],
];

/** Haut coupé : on vide le bas du torse (couche de base y 20-32, veste y 36-48) et des volumes qui y pendent. */
function crop(img) {
    const k = img.w / 64;
    for (let y = 0; y < img.h; y++) for (let x = 16 * k; x < 40 * k; x++) {
        const v = y / k;
        if (v >= 26.5 && v < 32 || v >= 42.5 && v < 48) img.px[(y * img.w + x) * 4 + 3] = 0;
    }
    return img;
}

const DYES = {white: [240, 240, 240], light_gray: [157, 157, 151], gray: [71, 79, 82], black: [29, 29, 33], brown: [131, 84, 50], red: [176, 46, 38], orange: [249, 128, 29], yellow: [254, 216, 61], lime: [128, 199, 31], green: [94, 124, 22], cyan: [22, 156, 156], light_blue: [58, 179, 218], blue: [60, 68, 170], purple: [137, 50, 184], magenta: [199, 78, 189], pink: [243, 139, 170]};
const dye = c => Object.entries(DYES).sort((a, b) => Math.hypot(...a[1].map((v, i) => v - c[i])) - Math.hypot(...b[1].map((v, i) => v - c[i])))[0][0];
{
    const cat = JSON.parse(fs.readFileSync(path.join(RES, 'persomanager_clothes.json'), 'utf8')), names = new Map(cat.map(e => [e.id, e.name]));
    const ids = new Set(NEW.map(n => n[0])), sig = new Set(NEW.map(n => n[1] + '+' + (n[8] || (n[2] ? dye(hex(n[2])) : ''))));
    for (const [model, pre, name, fem, sex, brand] of RANGE) for (const [cn, col, dyeName, m, f] of PALETTE) {
        const id = pre + '_' + cn;
        const nm = name + ' ' + (fem ? f : m);
        if (id === model || ids.has(id) || (names.has(id) && names.get(id) !== nm) || sig.has(model + '+' + dyeName)) continue; // jamais un vêtement existant
        ids.add(id); sig.add(model + '+' + dyeName);
        NEW.push([id, model, col, nm, sex || '', brand || '', '', false, dyeName]);
    }
}

/** Couleur dominante (opaque) d'une texture. */
function mainColor(img) {
    const bins = new Map();
    for (let p = 0; p < img.px.length; p += 4) {
        if (img.px[p + 3] < 128) continue;
        const k = (img.px[p] >> 4) + ',' + (img.px[p + 1] >> 4) + ',' + (img.px[p + 2] >> 4);
        bins.set(k, (bins.get(k) || 0) + 1);
    }
    const best = [...bins.entries()].sort((a, b) => b[1] - a[1])[0][0].split(',').map(Number);
    let s = [0, 0, 0], n = 0;
    for (let p = 0; p < img.px.length; p += 4) if (img.px[p + 3] >= 128 && (img.px[p] >> 4) === best[0] && (img.px[p + 1] >> 4) === best[1] && (img.px[p + 2] >> 4) === best[2]) { s[0] += img.px[p]; s[1] += img.px[p + 1]; s[2] += img.px[p + 2]; n++; }
    return s.map(v => v / n);
}
/** Recolore les pixels proches de la couleur dominante, en gardant leurs nuances (ombres, plis, coutures). */
function recolor(img, from, to) {
    const lf = Math.max(8, lum(...from)), out = Float32Array.from(img.px);
    for (let p = 0; p < out.length; p += 4) {
        if (out[p + 3] < 8) continue;
        const c = [out[p], out[p + 1], out[p + 2]];
        const dc = Math.hypot(c[0] - from[0], c[1] - from[1], c[2] - from[2]);
        // même teinte que le fond du vêtement, plus clair ou plus sombre : on garde le rapport de luminosité
        const k = lum(...c) / lf, chroma = Math.hypot(...c.map((v, i) => v - from[i] * k));
        if (dc > 70 && chroma > 30) continue;
        for (let i = 0; i < 3; i++) out[p + i] = to[i] * k;
    }
    return {w: img.w, h: img.h, px: out};
}
function addOutfits() {
    const jsonFile = path.join(RES, 'persomanager_clothes.json');
    const cat = JSON.parse(fs.readFileSync(jsonFile, 'utf8'));
    const langs = ['fr_fr', 'en_us'].map(l => [l, JSON.parse(fs.readFileSync(path.join(A, 'lang', l + '.json'), 'utf8'))]);
    const tags = {}, tagFile = s => path.join(RES, 'data/curios/tags/items/clothing_' + s.toLowerCase() + '.json');
    for (const [id, base, col, name, gender, brand, logo, cropped, dyeName] of NEW) {
        const src = cat.find(o => o.id === base), tint = !!dyeName; // déclinaison de la gamme : teinte au rendu sur les calques du modèle
        const from = mainColor(L.readPng(path.join(A, 'textures/clothing', base + '.png'))), to = col ? hex(col) : from.map(Math.round);
        for (const suf of ['', '_slim']) {
            const f = path.join(A, 'textures/clothing', base + suf + '.png');
            if (tint || !fs.existsSync(f)) continue;
            const r = col ? recolor(L.readPng(f), from, to) : L.readPng(f);
            if (logo && brand) for (const [x, y] of RC.logoPixels(brand, RC.whereOf(src.slot))) { const o = (y * 64 + x) * 4; if (r.px[o + 3] > 128) [r.px[o], r.px[o + 1], r.px[o + 2]] = hex(logo); }
            if (logo && !brand) for (let y = 23; y < 26; y++) for (let x = 23; x < 25; x++) { const o = (y * 64 + x) * 4; if (r.px[o + 3] > 128) [r.px[o], r.px[o + 1], r.px[o + 2]] = hex(logo); } // cœur du tournesol
            if (cropped) crop(r);
            L.writePng(path.join(A, 'textures/clothing', id + suf + '.png'), r.w, r.h, r.px);
        }
        if (!tint) {
        const icon = recolor(L.readPng(path.join(A, 'textures/item', base + '.png')), mainColor(L.readPng(path.join(A, 'textures/item', base + '.png'))), to);
        L.writePng(path.join(A, 'textures/item', id + '.png'), icon.w, icon.h, icon.px);
        }
        fs.writeFileSync(path.join(A, 'models/item', id + '.json'), JSON.stringify({parent: 'item/generated', textures: tint ? {layer0: 'persomanager:item/' + base + '_d', layer1: 'persomanager:item/' + base + '_t'} : {layer0: 'persomanager:item/' + id}}, null, 2));
        const e = {id, slot: src.slot, name};
        if (tint) e.model = base, e.tint = col;
        if (gender || src.gender) e.gender = gender || src.gender;
        if (brand || src.brand) e.brand = brand || src.brand;
        if (src.extras && !cropped) e.extras = src.extras.map(x => {
            const xc = hex(x.color), d = Math.hypot(...xc.map((v, i) => v - from[i]));
            return {...x, color: d < 70 ? toHex(to.map((v, i) => v * Math.max(1, lum(...xc)) / Math.max(8, lum(...from)))) : x.color};
        });
        const i = cat.findIndex(o => o.id === id);
        if (i >= 0) cat[i] = e; else cat.push(e);
        for (const [, l] of langs) l['item.persomanager.' + id] = name;
        // portable (emplacement Curios) ; les vêtements s'achètent dans les dressings, sans recette
        const t = tags[src.slot] ??= JSON.parse(fs.readFileSync(tagFile(src.slot), 'utf8'));
        if (!t.values.includes('persomanager:' + id)) t.values.push('persomanager:' + id);
    }
    for (const [s, t] of Object.entries(tags)) fs.writeFileSync(tagFile(s), JSON.stringify(t, null, 2));
    fs.writeFileSync(jsonFile, JSON.stringify(cat));
    for (const [l, o] of langs) fs.writeFileSync(path.join(A, 'lang', l + '.json'), JSON.stringify(o, null, 2) + '\n');
}

// ------------------------------------------------------------------ niveaux de qualité des vêtements
function material(id) {
    if (/jean|denim/.test(id)) return 'denim';
    if (/bonnet|pull|cardigan|nordik|noel|col_roule/.test(id)) return 'knit';
    if (/doudoune/.test(id)) return 'quilt';
    if (/cuir|bottes|rangers|mocassins|chaussures|bottines|talons|sandales|ballerines|tongs/.test(id)) return 'leather';
    if (/casque|impermeable/.test(id)) return 'plastic';
    return 'cotton';
}
/** Relief de la matière en pixels de sortie (motif de même finesse à chaque niveau). */
function weave(mat, X, Y, s) {
    switch (mat) {
        case 'denim': return 0.07 * Math.sin((X + Y) * Math.PI / 2) + 0.05 * (fbm(X / 3, Y / 40, s, 2) - 0.5);
        case 'knit': { const c = X % 4, v = (Y + Math.abs(c - 1.5)) % 3; return 0.08 * (v < 1.5 ? 1 : -1) * (c === 0 || c === 3 ? 0.6 : 1); }
        case 'quilt': return 0.025 * Math.sin(X * 0.9) * Math.sin(Y * 0.9);
        case 'leather': return 0.05 * (fbm(X / 2, Y / 2, s, 2) - 0.5) + 0.03 * (hash(X, Y, s) - 0.5);
        case 'plastic': return 0.012 * (hash(X, Y, s) - 0.5);
        default: return 0.035 * ((X & 1) ^ (Y & 1) ? 1 : -1) + 0.03 * (hash(X, Y, s) - 0.5);
    }
}
function upscale(img, size, mat, realistic, seed) {
    const k = size / img.w, out = new Float32Array(size * size * 4), W = img.w;
    const at = (x, y) => (Math.min(W - 1, Math.max(0, y)) * W + Math.min(W - 1, Math.max(0, x))) * 4;
    const near = (a, b) => img.px[b + 3] > 128 && Math.hypot(img.px[a] - img.px[b], img.px[a + 1] - img.px[b + 1], img.px[a + 2] - img.px[b + 2]) < 36;
    const amp = Math.min(1, (k - 1) / 3) * (realistic ? 1.35 : 1);
    for (let Y = 0; Y < size; Y++) for (let X = 0; X < size; X++) {
        const u = (X + 0.5) / k, v = (Y + 0.5) / k, sx = Math.floor(u), sy = Math.floor(v), o = at(sx, sy), d = (Y * size + X) * 4;
        if (img.px[o + 3] < 8) continue;
        // lissage seulement entre pixels de même couleur : les détails (boutons, logos, coutures) restent nets
        const fx = u - sx - 0.5, fy = v - sy - 0.5, nx = sx + Math.sign(fx), ny = sy + Math.sign(fy);
        let c = [0, 0, 0], wsum = 0;
        for (const [x, y, w] of [[sx, sy, (1 - Math.abs(fx)) * (1 - Math.abs(fy))], [nx, sy, Math.abs(fx) * (1 - Math.abs(fy))], [sx, ny, (1 - Math.abs(fx)) * Math.abs(fy)], [nx, ny, Math.abs(fx) * Math.abs(fy)]]) {
            const p = at(x, y);
            if (p !== o && !near(o, p)) continue;
            for (let i = 0; i < 3; i++) c[i] += img.px[p + i] * w;
            wsum += w;
        }
        c = c.map(x => x / wsum);
        // couture sombre là où le tissu change de couleur ou s'arrête
        let seam = 1;
        if (k > 1) {
            const e = 0.6 / k + 0.04;
            for (const [dx, dy, dist] of [[-1, 0, u - sx], [1, 0, sx + 1 - u], [0, -1, v - sy], [0, 1, sy + 1 - v]]) {
                if (dist > e) continue;
                const p = at(sx + dx, sy + dy);
                if (!near(o, p)) seam = Math.min(seam, 0.84 + 0.16 * dist / e);
            }
        }
        let f = 1 + weave(mat, X, Y, seed) * amp;
        if (realistic) f *= 1 + (fbm(X / 40, Y / 60, seed + 3, 3) - 0.5) * 0.12; // plis larges
        for (let i = 0; i < 3; i++) out[d + i] = c[i] * f * seam;
        out[d + 3] = img.px[o + 3];
    }
    return out;
}
function down(img, size) {
    const f = img.w / size, out = new Float32Array(size * size * 4);
    for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) {
        let r = 0, g = 0, b = 0, a = 0, n = 0;
        for (let j = y * f; j < (y + 1) * f; j++) for (let i = x * f; i < (x + 1) * f; i++) {
            const o = (j * img.w + i) * 4, al = img.px[o + 3];
            r += img.px[o] * al; g += img.px[o + 1] * al; b += img.px[o + 2] * al; a += al; n++;
        }
        const d = (y * size + x) * 4;
        if (a) { out[d] = r / a; out[d + 1] = g / a; out[d + 2] = b / a; }
        out[d + 3] = a / n > 100 ? 255 : 0; // contour net : pas de demi-transparence sur le corps
    }
    return out;
}
/**
 * Chaque vêtement est peint en 512 (tools/clothes512.js), puis réduit : 256, 128, 64 (texture de base et niveau Bas), 32.
 * Couleur principale : celle de la nouvelle tenue, sinon mémorisée dans clothes_main.json (lue une fois sur l'ancien patron 64).
 */
function clothingLevels() {
    const C5 = require('./clothes512');
    const cat = JSON.parse(fs.readFileSync(path.join(RES, 'persomanager_clothes.json'), 'utf8'));
    for (const lvl of ['ultra', 'very_low_16', 'very_low']) fs.rmSync(path.join(Q, lvl), {recursive: true, force: true});
    const only = process.argv.find(a => a.startsWith('--only='));
    const dir = path.join(A, 'textures/clothing'), mainFile = path.join(__dirname, 'clothes_main.json');
    const mains = fs.existsSync(mainFile) ? JSON.parse(fs.readFileSync(mainFile, 'utf8')) : {};
    const news = Object.fromEntries(NEW.map(n => [n[0], n]));
    const rootOf = id => news[id] ? rootOf(news[id][1]) : id;
    const chainOf = id => news[id] ? [...chainOf(news[id][1]), id] : [id];
    // déclinaisons teintes : pas de texture propre ; le modèle fournit deux calques, _t (tissu en blanc, teint en jeu) et _d (le reste)
    const wr = (rel, size, px, soft) => { L.writePng(path.join(RES, rel), size, size, P.down(px, 512, size, soft)); for (const [lvl, sz] of Object.entries(soft ? ICON_LEVELS : LEVELS)) L.writePng(path.join(Q, lvl, rel), sz, sz, sz === 512 ? px : P.down(px, 512, sz, soft)); };
    const split = (a, b) => { // a : tissu blanc, b : tissu gris ; ce qui change entre les deux est le tissu
        const t = new Float32Array(a.length), d = new Float32Array(a.length);
        for (let i = 0; i < a.length; i += 4) {
            if (a[i + 3] < 8) continue;
            const diff = Math.abs(a[i] + a[i + 1] + a[i + 2] - b[i] - b[i + 1] - b[i + 2]) / 3, dst = diff > 12 ? t : d;
            for (let k = 0; k < 4; k++) dst[i + k] = a[i + k];
        }
        return [t, d];
    };
    const tintIds = new Set(cat.filter(e => e.tint).map(e => e.id));
    for (const m of new Set(cat.filter(e => e.tint).map(e => e.model))) {
        const e = cat.find(x => x.id === m), n = news[m], logo = n && n[6] ? hex(n[6]) : null, arg = {id: m, root: rootOf(m), chain: chainOf(m), slot: e.slot, brand: e.brand};
        C5.noAuto = true;
        for (const slim of e.slot === 'TOP' ? [false, true] : [false]) {
            const a = P.render(arg, [255, 255, 255], logo, slim), b = P.render(arg, [175, 175, 175], logo, slim), [t, d] = split(a, b), sfx = slim ? '_slim' : '';
            wr('assets/persomanager/textures/clothing/' + m + '_t' + sfx + '.png', 64, t, false);
            wr('assets/persomanager/textures/clothing/' + m + '_d' + sfx + '.png', 64, d, false);
            if (!slim) { const mm = hex(mains[m] || toHex(mainColor(L.readPng(path.join(dir, m + '.png'))))), ex = c => ({...e, extras: (e.extras || []).map(x => Math.hypot(...hex(x.color).map((v, i) => v - mm[i])) < 70 ? {...x, color: c} : x)}); const [it, id] = split(P.icon(a, ex('FFFFFF')), P.icon(b, ex('AFAFAF'))); wr('assets/persomanager/textures/item/' + m + '_t.png', 32, it, true); wr('assets/persomanager/textures/item/' + m + '_d.png', 32, id, true); }
        }
        C5.noAuto = false;
    }
    for (const id of tintIds) for (const root of [RES, ...Object.keys(LEVELS).map(l => path.join(Q, l))]) for (const rel of ['clothing/' + id, 'clothing/' + id + '_slim', 'item/' + id])
        fs.rmSync(path.join(root, 'assets/persomanager/textures', rel + '.png'), {force: true});
    for (const e of cat) {
        if (e.tint) continue;
        if (only && !e.id.startsWith(only.slice(7))) continue;
        if (!mains[e.id]) mains[e.id] = toHex(mainColor(L.readPng(path.join(dir, e.id + '.png'))));
        const n = news[e.id], main = hex(n && n[2] ? n[2] : mains[e.id]);
        const logo = n && n[6] ? hex(n[6]) : null;
        for (const slim of e.slot === 'TOP' ? [false, true] : [false]) {
            const f = e.id + (slim ? '_slim' : '') + '.png';
            const px = P.render({id: e.id, root: rootOf(e.id), chain: chainOf(e.id), slot: e.slot, brand: e.brand}, main, logo, slim);
            L.writePng(path.join(dir, f), 64, 64, P.down(px, 512, 64, false));
            for (const [lvl, size] of Object.entries(LEVELS)) L.writePng(path.join(Q, lvl, 'assets/persomanager/textures/clothing', f), size, size, size === 512 ? px : P.down(px, 512, size, false));
            if (!slim) { // icône d'item : le vêtement à plat (32 en base, plus de 16)
                const ic = P.icon(px, e), rel = 'assets/persomanager/textures/item/' + e.id + '.png';
                L.writePng(path.join(RES, rel), 32, 32, P.down(ic, 512, 32, true));
                for (const [lvl, size] of Object.entries(ICON_LEVELS)) L.writePng(path.join(Q, lvl, rel), size, size, P.down(ic, 512, size, true));
            }
        }
    }
    fs.writeFileSync(mainFile, JSON.stringify(mains, null, 1));
}

// ------------------------------------------------------------------ cheveux (gris, teintés en jeu)
/** Mèches fines, raccordées sur les bords, reflets doux ; même luminosité moyenne que l'ancienne texture (~220). */
function hair(size, seed = 5) {
    const px = new Float32Array(size * size * 4), strands = Math.max(16, size / 2);
    for (let Y = 0; Y < size; Y++) for (let X = 0; X < size; X++) {
        const u = X / size, v = Y / size;
        // chaque mèche ondule un peu ; tout est périodique pour que les boîtes se raccordent
        const wave = 0.01 * Math.sin(Math.PI * 2 * (2 * v + 3 * u));
        const t = ((u + wave) * strands) % strands, i = Math.floor(t), fr = t - i;
        const shade = 0.86 + 0.14 * hash(i % strands, 7, seed);
        const edge = 1 - 0.18 * Math.pow(Math.abs(fr - 0.5) * 2, 3);
        const lenVar = 0.97 + 0.03 * Math.sin(v * Math.PI * 2 * 3 + i * 2.3);
        const sheen = 1 + 0.08 * Math.max(0, Math.sin(v * Math.PI * 2 + 0.6)) * (0.5 + 0.5 * Math.sin(i * 1.3));
        const val = 232 * shade * edge * lenVar * sheen;
        const d = (Y * size + X) * 4;
        px[d] = px[d + 1] = px[d + 2] = Math.min(255, val);
        px[d + 3] = 255;
    }
    return px;
}
function hairLevels() {
    const rel = 'assets/persomanager/textures/entity/hair.png';
    const h = P.hair(512);
    L.writePng(path.join(RES, rel), 64, 64, P.down(h, 512, 64, false));
    for (const [lvl, size] of Object.entries(LEVELS)) L.writePng(path.join(Q, lvl, rel), size, size, size === 512 ? h : P.down(h, 512, size, false));
}

// ------------------------------------------------------------------ cases vides : silhouette grise du vêtement type (comme les cases d'armure)
function slotLevels() {
    const cat = JSON.parse(fs.readFileSync(path.join(RES, 'persomanager_clothes.json'), 'utf8')), mains = JSON.parse(fs.readFileSync(path.join(__dirname, 'clothes_main.json'), 'utf8'));
    for (const [slot, id] of [['head', 'casquette_noire'], ['top', 'tshirt_blanc'], ['legs', 'jean_bleu'], ['feet', 'baskets_blanches']]) {
        const e = cat.find(x => x.id === id), ic = P.icon(P.render({...e, root: id}, hex(mains[id]), null, false), e), out = new Float32Array(ic.length);
        for (let i = 0; i < ic.length; i += 4) { // relief gardé, teinte grise, ton bas des cases vanilla
            const l = lum(ic[i], ic[i + 1], ic[i + 2]) / 255, v = 70 + 70 * Math.pow(l, 0.5);
            out[i] = out[i + 1] = out[i + 2] = v; out[i + 3] = ic[i + 3] * 0.75;
        }
        const rel = 'assets/persomanager/textures/slot/clothing_' + slot + '.png';
        L.writePng(path.join(RES, rel), 32, 32, P.down(out, 512, 32, true));
        for (const [lvl, size] of Object.entries(ICON_LEVELS)) L.writePng(path.join(Q, lvl, rel), size, size, P.down(out, 512, size, true));
    }
}

if (process.argv.includes('--outfits')) addOutfits();
clothingLevels();
hairLevels();
slotLevels();
console.log('PersoManager : textures générées');
