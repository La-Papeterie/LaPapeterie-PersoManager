// Sous-vêtements (64x64) : textures sur le modèle du joueur, icônes, modèles d'objet, catalogue, tags et noms.
// Usage : node tools/gen_underwear.js   (depuis le dossier du mod ; lib.js vient de LaPapeterie-Qualite/tools/scratch)
'use strict';
const fs = require('fs'), path = require('path');
const root = path.resolve(__dirname, '..');
const L = require(path.resolve(root, '../LaPapeterie-Qualite-main/tools/scratch/lib.js'));
const S = 64;

const WHITE = 0xEDEDEA, BLACK = 0x1F2024, GREY = 0x7F838B, BLUE = 0x34527C, PINK = 0xE6B3C2;
const shade = (c, k) => [16, 8, 0].map(s => Math.max(0, Math.min(255, Math.round(((c >> s) & 255) * k))));
const rgb = c => [(c >> 16) & 255, (c >> 8) & 255, c & 255];

// id, nom fr, nom en, sexe, type, couleur, motif
const ITEMS = [
    ['slip_blanc', 'Slip blanc', 'White briefs', 'M', 'slip', WHITE],
    ['slip_noir', 'Slip noir', 'Black briefs', 'M', 'slip', BLACK],
    ['boxer_gris', 'Boxer gris', 'Grey boxers', 'M', 'boxer', GREY],
    ['boxer_noir', 'Boxer noir', 'Black boxers', 'M', 'boxer', BLACK],
    ['boxer_bleu', 'Boxer bleu', 'Blue boxers', 'M', 'boxer', BLUE],
    ['boxer_carreaux', 'Boxer à carreaux', 'Checked boxers', 'M', 'boxer', BLUE, 'check'],
    ['calecon_blanc', 'Caleçon blanc', 'White long shorts', 'M', 'calecon', WHITE],
    ['culotte_blanche', 'Culotte blanche', 'White panties', 'F', 'culotte', WHITE],
    ['culotte_noire', 'Culotte noire', 'Black panties', 'F', 'culotte', BLACK],
    ['culotte_rose', 'Culotte rose', 'Pink panties', 'F', 'culotte', PINK],
    ['shorty_noir', 'Shorty noir', 'Black shorty', 'F', 'shorty', BLACK],
    ['shorty_blanc', 'Shorty blanc', 'White shorty', 'F', 'shorty', WHITE],
    ['soutien_gorge_blanc', 'Soutien-gorge blanc', 'White bra', 'F', 'bra', WHITE],
    ['soutien_gorge_noir', 'Soutien-gorge noir', 'Black bra', 'F', 'bra', BLACK],
    ['soutien_gorge_rose', 'Soutien-gorge rose', 'Pink bra', 'F', 'bra', PINK],
    ['brassiere_sport_noire', 'Brassière de sport noire', 'Black sports bra', 'F', 'sport', BLACK],
    ['brassiere_sport_grise', 'Brassière de sport grise', 'Grey sports bra', 'F', 'sport', GREY],
    ['maillot_corps_blanc', 'Maillot de corps blanc', 'White undershirt', 'M', 'tank', WHITE],
    ['maillot_corps_noir', 'Maillot de corps noir', 'Black undershirt', 'M', 'tank', BLACK],
];

// ---- texture de peau 64x64 : faces du corps et des jambes ----
function skin(type, color, pattern) {
    const px = new Uint8Array(S * S * 4);
    const set = (x, y, c) => { px.set([...c, 255], (y * S + x) * 4); };
    const base = rgb(color), dark = shade(color, 0.78), light = shade(color, 1.12);
    const BODY = [[20, 20, 8], [32, 20, 8], [16, 20, 4], [28, 20, 4]]; // devant, dos, côtés
    const LEGS = [[4, 20], [12, 20], [0, 20], [8, 20], [20, 52], [28, 52], [16, 52], [24, 52]];
    const body = (r0, r1, f) => { for (const [x0, y0, w] of BODY) for (let r = r0; r <= r1; r++) for (let x = 0; x < w; x++) f(x0 + x, y0 + r, x, r, w); };
    const legs = (r0, r1, f) => { for (const [x0, y0] of LEGS) for (let r = r0; r <= r1; r++) for (let x = 0; x < 4; x++) f(x0 + x, y0 + r, x, r, 4); };
    const fill = (x, y, lx, r) => {
        let c = base;
        if (pattern === 'check') c = ((lx >> 1) + (r >> 1)) % 2 ? shade(color, 1.35) : base;
        else if ((lx + r) % 5 === 0) c = shade(color, 0.96); // grain du tissu
        set(x, y, c);
    };
    const band = (x, y, lx, r, rr) => set(x, y, rr === 0 ? dark : base);
    switch (type) {
        case 'slip': case 'culotte':
            body(8, 11, (x, y, lx, r, w) => {
                if (w === 4 && r > 9) return; // échancrure sur les côtés
                if (r === 8) set(x, y, type === 'slip' ? dark : light); else fill(x, y, lx, r);
            });
            break;
        case 'shorty':
            body(8, 11, (x, y, lx, r) => r === 8 ? set(x, y, light) : fill(x, y, lx, r));
            legs(0, 1, fill);
            break;
        case 'boxer': case 'calecon': {
            const n = type === 'boxer' ? 3 : 5;
            body(8, 11, (x, y, lx, r) => r === 8 ? set(x, y, dark) : fill(x, y, lx, r));
            legs(0, n, (x, y, lx, r) => r === n ? set(x, y, dark) : fill(x, y, lx, r));
            break;
        }
        case 'bra':
            // bonnets (devant), bande (tout autour), bretelles
            body(5, 5, (x, y) => set(x, y, base));
            body(2, 4, (x, y, lx, r, w) => { if (x >= 20 && x < 28 && y < 25 && (lx < 3 || lx > 4)) set(x, y, r === 4 ? dark : base); });
            for (const lx of [1, 6]) for (let r = 0; r <= 1; r++) set(20 + lx, 20 + r, base); // bretelles devant
            for (const lx of [1, 6]) for (let r = 0; r <= 4; r++) set(32 + lx, 20 + r, base); // bretelles dos
            for (const lx of [1, 2, 5, 6]) for (let y = 16; y < 20; y++) set(20 + lx, y, base); // épaules
            set(35, 25, dark); set(36, 25, dark); // agrafe
            break;
        case 'sport':
            body(1, 6, (x, y, lx, r, w) => {
                if (x >= 16 && x < 32 && w === 4 && r < 2) return; // emmanchures
                if (r === 6) set(x, y, dark); else if (r === 1 && w === 8 && (lx < 2 || lx > 5)) return; else fill(x, y, lx, r);
            });
            for (const lx of [1, 2, 5, 6]) for (let y = 16; y < 20; y++) set(20 + lx, y, base);
            break;
        case 'tank':
            body(0, 11, (x, y, lx, r, w) => {
                if (w === 4 && r < 4) return; // emmanchures
                if (w === 8 && r < 4 && (lx === 0 || lx === 7)) return;
                if (w === 8 && r < 2 && x < 28 && lx > 2 && lx < 5) return; // encolure
                fill(x, y, lx, r);
            });
            for (const lx of [1, 2, 5, 6]) for (let y = 16; y < 20; y++) set(20 + lx, y, base);
            break;
    }
    return px;
}

// ---- icône d'inventaire 64x64 : silhouette à plat avec liseré ----
function icon(type, color, pattern) {
    const mask = (x, y) => {
        const cx = 32, dx = Math.abs(x - cx);
        switch (type) {
            case 'slip': case 'culotte': return y >= 22 && y < 27 && dx < 20 || y >= 27 && y < 46 && dx < 20 - (y - 27) * 0.9;
            case 'boxer': return y >= 18 && y < 50 && dx < 18 && !(y > 36 && dx < 2);
            case 'calecon': return y >= 16 && y < 54 && dx < 18 && !(y > 36 && dx < 2);
            case 'shorty': return y >= 20 && y < 46 && dx < 19 && !(y > 38 && dx < 2);
            case 'bra': return (Math.hypot(dx - 10, y - 34) < 8.4 && y > 30 && dx > 1.5) || (y >= 41 && y < 46 && dx < 21) || (dx >= 8.5 && dx < 11.5 && y >= 14 && y < 30);
            case 'sport': return y >= 22 && y < 50 && dx < 17 && !(y < 30 && dx < 7) && !(y < 28 && dx > 14);
            case 'tank': return y >= 12 && y < 54 && dx < 16 && !(y < 26 && dx > 12) && !(y < 20 && dx < 7);
        }
        return false;
    };
    const px = new Uint8Array(S * S * 4), base = rgb(color), edge = shade(color, 0.55), dark = shade(color, 0.8);
    for (let y = 0; y < S; y++) for (let x = 0; x < S; x++) {
        if (!mask(x, y)) continue;
        const border = !mask(x - 1, y) || !mask(x + 1, y) || !mask(x, y - 1) || !mask(x, y + 1);
        let c = border ? edge : base;
        if (!border && pattern === 'check' && ((x >> 2) + (y >> 2)) % 2) c = shade(color, 1.35);
        else if (!border && (y === 24 && (type === 'slip' || type === 'culotte') || y === 19 && type.startsWith('boxer') || y === 42 && type === 'bra')) c = dark;
        px.set([...c, 255], (y * S + x) * 4);
    }
    return px;
}

const out = [];
const json = (f, o) => { fs.mkdirSync(path.dirname(f), {recursive: true}); fs.writeFileSync(f, JSON.stringify(o, null, 2) + '\n'); };
for (const res of ['src/main/resources', 'fabric/src/main/resources']) {
    const R = path.join(root, res), A = path.join(R, 'assets/persomanager');
    for (const [id, fr, en, sex, type, color, pattern] of ITEMS) {
        const sk = skin(type, color, pattern);
        L.writePng(path.join(A, 'textures/clothing', id + '.png'), S, S, sk);
        L.writePng(path.join(A, 'textures/clothing', id + '_slim.png'), S, S, sk);
        L.writePng(path.join(A, 'textures/item', id + '.png'), S, S, icon(type, color, pattern));
        json(path.join(A, 'models/item', id + '.json'), {parent: 'item/generated', textures: {layer0: 'persomanager:item/' + id}});
    }
    // catalogue
    const cf = path.join(R, 'persomanager_clothes.json');
    const cat = JSON.parse(fs.readFileSync(cf, 'utf8')).filter(e => !e.under);
    for (const [id, fr, , sex] of ITEMS) cat.push({id, slot: 'TOP', name: fr, gender: sex, under: true});
    fs.writeFileSync(cf, JSON.stringify(cat));
    // tags : un sous-vêtement se porte dans l'emplacement « haut » (il porte le pull et la doudoune sur lui)
    const ids = ITEMS.map(i => 'persomanager:' + i[0]);
    for (const tf of ['data/curios/tags/items/clothing_top.json', 'data/trinkets/tags/items/chest/clothing.json']) {
        const f = path.join(R, tf); if (!fs.existsSync(f)) continue;
        const t = JSON.parse(fs.readFileSync(f, 'utf8'));
        t.values = [...t.values.filter(v => !ids.includes(v)), ...ids];
        fs.writeFileSync(f, JSON.stringify(t, null, 2));
    }
    for (const [lang, k] of [['fr_fr', 1], ['en_us', 2]]) {
        const f = path.join(A, 'lang', lang + '.json'), o = JSON.parse(fs.readFileSync(f, 'utf8'));
        for (const it of ITEMS) o['item.persomanager.' + it[0]] = it[k];
        fs.writeFileSync(f, JSON.stringify(o, null, 2) + '\n');
    }
}
console.log(ITEMS.length + ' sous-vêtements');
