import assert from 'node:assert/strict';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { gzipSync, gunzipSync } from 'node:zlib';

const target = new URL('../src/main/resources/assets/hbm/structures/sites/', import.meta.url);
const air = 'air';
const asphalt = 'hbm:tile.asphalt';
const concrete = 'hbm:tile.concrete_smooth';
const cracked = 'hbm:tile.brick_concrete_cracked';
const office = 'POOL_FILING_CABINET';
const supplies = 'POOL_GENERIC';
const parts = 'POOL_MACHINE_PARTS';
const lab = 'POOL_VAULT_LAB';
const lockers = 'POOL_VAULT_LOCKERS';

function integer(value, bytes = 4) {
    const buffer = Buffer.alloc(bytes);
    buffer.writeIntBE(value, 0, bytes);
    return buffer;
}

function string(value) {
    const bytes = Buffer.from(value);
    return Buffer.concat([integer(bytes.length, 2), bytes]);
}

const tag = (type, name, payload) => Buffer.concat([integer(type, 1), string(name), payload]);
const numberTag = (name, value) => tag(3, name, integer(value));
const stringTag = (name, value) => tag(8, name, string(value));
const compound = (...tags) => Buffer.concat([...tags, integer(0, 1)]);
const list = (name, type, items) => tag(9, name, Buffer.concat([integer(type, 1), integer(items.length), ...items]));

class Site {
    constructor(name, width, height, length, foundation, ground = 0) {
        this.name = name;
        this.size = [width, height, length];
        this.foundation = foundation;
        this.ground = ground;
        this.blocks = new Map();
    }

    block(x, y, z, name, meta = 0, details = {}) {
        const pos = [x, y, z];
        assert(pos.every((coord, axis) => Number.isInteger(coord) && coord >= 0 && coord < this.size[axis]),
            `${this.name}: block outside template at ${pos}`);
        this.blocks.set(pos.join(','), { pos, name: name.includes(':') ? name : 'minecraft:' + name, meta, ...details });
    }

    fill(x1, y1, z1, x2, y2, z2, name, meta = 0) {
        for (let x = x1; x <= x2; x++) {
            for (let y = y1; y <= y2; y++) {
                for (let z = z1; z <= z2; z++) this.block(x, y, z, name, meta);
            }
        }
    }

    room(x1, y1, z1, x2, y2, z2, walls, floor = walls, roof = walls) {
        this.fill(x1, y1, z1, x2, y2, z2, walls);
        this.fill(x1 + 1, y1 + 1, z1 + 1, x2 - 1, y2 - 1, z2 - 1, air);
        this.fill(x1, y1, z1, x2, y1, z2, floor);
        this.fill(x1, y2, z1, x2, y2, z2, roof);
    }

    chest(x, y, z, pool, rolls, meta = 3) {
        this.block(x, y, z, 'chest', meta, { pool, rolls });
    }

    sign(x, y, z, lines, meta = 0) {
        assert(lines.length <= 4 && lines.every(line => line.length <= 15));
        this.block(x, y, z, 'standing_sign', meta, { lines });
    }

    nbt() {
        const states = new Map();
        const blocks = [];
        for (const { pos, name, meta, pool, rolls, lines } of this.blocks.values()) {
            const key = `${name} ${meta}`;
            if (!states.has(key)) {
                const nbt = compound(stringTag('Name', name), tag(10, 'Properties', compound(stringTag('meta', String(meta)))));
                states.set(key, { index: states.size, nbt });
            }
            const tags = [list('pos', 3, pos.map(coord => integer(coord))), numberTag('state', states.get(key).index)];
            if (pool) tags.push(stringTag('lootPool', pool), numberTag('lootRolls', rolls));
            if (lines) tags.push(tag(10, 'nbt', compound(stringTag('id', 'Sign'),
                ...Array.from({ length: 4 }, (_, index) => stringTag('Text' + (index + 1), lines[index] ?? '')))));
            blocks.push(compound(...tags));
        }
        const foundation = this.foundation.includes(':') ? this.foundation : 'minecraft:' + this.foundation;
        return tag(10, '', compound(numberTag('version', 1), list('size', 3, this.size.map(axis => integer(axis))),
            stringTag('foundation', foundation), numberTag('groundLevel', this.ground),
            list('palette', 10, [...states.values()].map(state => state.nbt)), list('blocks', 10, blocks),
            list('entities', 10, [])));
    }
}

function pyramids() {
    const site = new Site('great-pyramids', 59, 24, 43, 'sandstone');
    for (const [x, z, radius] of [[20, 22, 17], [46, 14, 9]]) {
        for (let y = 0; y <= radius; y++) {
            const breadth = radius - y;
            site.fill(x - breadth, y, z - breadth, x + breadth, y, z + breadth, 'sandstone', y % 4 === 0 ? 2 : 0);
        }
        site.block(x, radius + 1, z, 'sandstone', 1);
        site.fill(x - 1, 1, z - 1, x + 1, 3, z + radius, air);
        site.fill(x - 4, 1, z - 6, x + 4, 5, z + 1, air);
        site.fill(x - 4, 0, z - 6, x + 4, 0, z + 1, 'sandstone', 2);
        for (const dx of [-3, 3]) {
            site.block(x + dx, 1, z - 5, 'sandstone', 1);
            site.block(x + dx, 2, z - 5, 'glowstone');
        }
        site.chest(x, 1, z - 5, radius > 10 ? 'POOL_EXPENSIVE' : supplies, 4);
        site.fill(x - 1, 0, z + radius + 1, x + 1, 0, 42, 'sandstone', 2);
        site.fill(x - 2, 1, z + radius, x - 2, 3, z + radius, 'sandstone', 1);
        site.fill(x + 2, 1, z + radius, x + 2, 3, z + radius, 'sandstone', 1);
    }
    return site;
}

function taxOffice() {
    const site = new Site('tax-administration', 37, 17, 33, concrete);
    site.fill(1, 0, 2, 35, 0, 32, 'stonebrick');
    site.room(4, 0, 4, 32, 6, 23, 'stonebrick', 'quartz_block', concrete);
    site.room(6, 6, 5, 30, 12, 22, 'quartz_block', concrete, concrete);
    site.fill(13, 0, 24, 23, 0, 32, 'quartz_block');
    site.fill(15, 1, 23, 21, 3, 23, air);
    site.fill(12, 5, 24, 24, 5, 27, 'quartz_block');
    for (const x of [13, 23]) site.fill(x, 1, 26, x, 4, 26, 'quartz_block', 2);
    for (const x of [8, 12, 16, 20, 24, 28]) {
        site.fill(x, 8, 22, x + 1, 10, 22, 'stained_glass', 11);
        site.fill(x, 8, 5, x + 1, 10, 5, 'stained_glass', 11);
    }
    for (const x of [7, 14, 21, 28]) {
        site.fill(x, 1, 15, x + 2, 1, 15, 'oak_stairs', 2);
        site.block(x + 1, 5, 17, 'glowstone');
        site.block(x + 1, 11, 13, 'glowstone');
    }
    site.fill(5, 1, 10, 31, 4, 10, 'stonebrick');
    site.fill(17, 1, 10, 19, 3, 10, air);
    for (let x = 8; x <= 25; x += 4) site.fill(x, 1, 6, x + 1, 2, 6, 'bookshelf');
    site.chest(11, 1, 6, office, 4);
    site.chest(26, 1, 6, office, 4);
    site.chest(25, 7, 7, 'POOL_OFFICE_TRASH', 3);
    // Rear stairwell rises toward the upper archive.
    site.fill(7, 6, 11, 9, 6, 16, air);
    for (let step = 0; step < 6; step++) site.fill(7, 1 + step, 16 - step, 9, 1 + step, 16 - step, 'stone_brick_stairs', 3);
    site.sign(18, 1, 29, ['Alder County', 'Tax Office']);
    return site;
}

function desertResearch() {
    const site = new Site('desert-research-site', 59, 18, 49, concrete);
    site.fill(1, 0, 1, 57, 0, 47, 'sandstone', 2);
    site.fill(21, 0, 2, 33, 0, 48, asphalt);
    for (let z = 4; z < 47; z += 6) site.fill(27, 0, z, 27, 0, z + 2, 'quartz_block');
    site.fill(1, 1, 1, 57, 2, 1, 'iron_bars');
    site.fill(1, 1, 47, 20, 2, 47, 'iron_bars');
    site.fill(34, 1, 47, 57, 2, 47, 'iron_bars');
    for (const x of [1, 57]) site.fill(x, 1, 2, x, 2, 46, 'iron_bars');
    site.room(3, 0, 5, 19, 8, 27, concrete, asphalt, concrete);
    site.fill(19, 1, 10, 19, 6, 21, air);
    for (const x of [5, 17]) site.fill(x, 8, 8, x, 8, 24, 'glowstone');
    site.room(36, 0, 9, 54, 6, 30, concrete);
    site.fill(36, 1, 17, 36, 3, 20, air);
    site.fill(40, 2, 30, 50, 3, 30, 'stained_glass', 3);
    site.fill(38, 1, 11, 52, 1, 12, 'iron_block');
    for (const x of [39, 45, 51]) site.block(x, 5, 19, 'glowstone');
    site.chest(5, 1, 7, parts, 5);
    site.chest(51, 1, 15, lab, 4, 4);
    site.chest(38, 1, 27, lockers, 3, 5);
    site.room(14, 0, 37, 19, 4, 44, concrete);
    site.fill(19, 1, 39, 19, 2, 40, air);
    site.fill(16, 2, 37, 17, 2, 37, 'glass');
    site.fill(46, 1, 4, 46, 11, 4, 'iron_bars');
    site.fill(42, 11, 4, 50, 11, 4, 'iron_bars');
    site.fill(44, 12, 4, 48, 12, 4, 'iron_bars');
    site.block(46, 13, 4, 'redstone_block');
    site.sign(18, 1, 46, ['Dry Basin', 'Field Annex']);
    return site;
}

function suburbs() {
    const site = new Site('residential-suburbs', 59, 13, 57, 'cobblestone');
    site.fill(1, 0, 1, 57, 0, 55, 'grass');
    site.fill(26, 0, 0, 32, 0, 56, asphalt);
    site.fill(0, 0, 25, 58, 0, 31, asphalt);
    for (const x of [24, 25, 33, 34]) site.fill(x, 0, 1, x, 0, 55, 'stone');
    for (const z of [23, 24, 32, 33]) site.fill(1, 0, z, 57, 0, z, 'stone');
    site.fill(26, 0, 0, 32, 0, 56, asphalt);
    site.fill(26, 0, 25, 32, 0, 31, asphalt);
    for (const z of [3, 9, 15, 37, 43, 49]) site.fill(29, 0, z, 29, 0, z + 2, 'quartz_block');
    for (const x of [3, 9, 15, 39, 45, 51]) site.fill(x, 0, 28, x + 2, 0, 28, 'quartz_block');
    for (const z of [21, 35]) for (const x of [26, 28, 30, 32]) site.fill(x, 0, z, x, 0, z + 1, 'quartz_block');
    for (const x of [22, 36]) for (const z of [25, 27, 29, 31]) site.fill(x, 0, z, x + 1, 0, z, 'quartz_block');
    for (const [x, z, north, brick] of [[6, 6, false, true], [40, 7, false, false], [8, 38, true, false], [42, 39, true, true]]) {
        site.room(x, 0, z, x + 11, 5, z + 10, brick ? 'brick_block' : 'planks', 'planks', 'planks');
        for (let y = 0; y < 5; y++) site.fill(x + y, 5 + y, z - 1, x + 11 - y, 5 + y, z + 11, 'stained_hardened_clay', brick ? 14 : 12);
        const front = north ? z : z + 10;
        site.fill(x + 5, 1, front, x + 6, 3, front, air);
        for (const dx of [2, 8]) site.fill(x + dx, 2, front, x + dx + 1, 3, front, 'glass');
        site.fill(x + 5, 0, north ? 33 : front + 1, x + 6, 0, north ? front - 1 : 23, 'stonebrick');
        site.fill(x + 8, 1, z + 3, x + 8, 1, z + 5, 'oak_stairs', 1);
        site.block(x + 5, 4, z + 5, 'glowstone');
        site.chest(x + 2, 1, north ? z + 8 : z + 2, supplies, 3, north ? 2 : 3);
        const yard = north ? z + 12 : z - 3;
        site.fill(x + 1, 1, yard, x + 10, 1, yard, 'fence');
    }
    for (const x of [24, 34]) for (const z of [10, 46]) {
        site.fill(x, 1, z, x, 3, z, 'fence');
        site.block(x, 4, z, 'glowstone');
    }
    return site;
}

function industrialStorage() {
    const site = new Site('industrial-storage', 49, 14, 37, concrete);
    site.fill(1, 0, 1, 47, 0, 35, asphalt);
    site.room(3, 0, 4, 23, 8, 26, cracked, concrete, 'stone_slab');
    site.room(28, 0, 6, 45, 7, 24, cracked, concrete, concrete);
    site.fill(8, 1, 26, 15, 5, 26, air);
    site.fill(32, 1, 24, 39, 4, 24, air);
    site.fill(7, 8, 16, 12, 8, 21, air);
    site.fill(39, 7, 18, 42, 7, 21, air);
    for (const x of [5, 18, 30, 42]) {
        site.fill(x, 1, 9, x + 1, 2, 13, 'planks');
        site.fill(x, 1, 17, x + 1, 3, 19, 'hay_block');
        site.chest(x, 1, 15, x < 26 ? parts : supplies, 3);
    }
    site.fill(22, 1, 7, 22, 6, 7, 'iron_block');
    site.fill(4, 6, 7, 22, 6, 7, 'iron_bars');
    site.fill(9, 0, 27, 15, 0, 28, 'stained_hardened_clay', 4);
    site.fill(32, 0, 25, 39, 0, 26, 'stained_hardened_clay', 4);
    site.fill(3, 1, 29, 6, 1, 32, 'gravel');
    site.fill(41, 1, 31, 45, 1, 34, cracked);
    site.sign(25, 1, 31, ['Lark Freight', 'Storage Yard']);
    return site;
}

function undergroundResearch() {
    const site = new Site('underground-research', 39, 33, 33, concrete, 26);
    site.room(2, 0, 3, 36, 7, 29, concrete, 'stonebrick', concrete);
    for (const z of [12, 20]) {
        site.fill(3, 1, z, 35, 6, z, concrete);
        site.fill(17, 1, z, 21, 3, z, air);
    }
    for (const x of [12, 26]) {
        site.fill(x, 1, 4, x, 6, 11, concrete);
        site.fill(x, 1, 21, x, 6, 28, concrete);
        for (const z of [8, 25]) site.fill(x, 1, z, x, 3, z + 1, air);
    }
    for (const x of [7, 18, 31]) for (const z of [7, 16, 25]) site.block(x, 6, z, 'glowstone');
    for (const x of [4, 28]) {
        site.fill(x, 1, 5, x + 5, 1, 6, 'iron_block');
        site.fill(x + 1, 2, 5, x + 4, 3, 5, 'stained_glass', 3);
        site.fill(x, 1, 26, x + 5, 2, 27, 'bookshelf');
    }
    site.chest(6, 1, 8, lab, 5);
    site.chest(32, 1, 8, lab, 4, 4);
    site.chest(8, 1, 24, lockers, 4);
    site.chest(31, 1, 24, parts, 4, 4);
    site.room(16, 26, 13, 23, 31, 20, concrete);
    site.fill(18, 27, 20, 21, 29, 20, air);
    site.fill(17, 1, 14, 21, 26, 18, concrete);
    site.fill(18, 1, 15, 20, 26, 17, air);
    site.fill(18, 1, 18, 20, 3, 18, air);
    site.fill(19, 1, 15, 19, 26, 15, 'ladder', 3);
    for (const y of [6, 13, 20]) site.block(21, y, 16, 'glowstone');
    site.fill(18, 26, 21, 21, 26, 23, 'stonebrick');
    site.sign(20, 27, 22, ['Pine Ridge', 'Survey Station']);
    return site;
}

const check = process.argv.includes('--check');
if (!check) mkdirSync(target, { recursive: true });
for (const build of [pyramids, taxOffice, desertResearch, suburbs, industrialStorage, undergroundResearch]) {
    const site = build();
    const output = new URL(site.name + '.nbt', target);
    const nbt = site.nbt();
    if (check) assert(gunzipSync(readFileSync(output)).equals(nbt), `${site.name}: asset differs from source`);
    else writeFileSync(output, gzipSync(nbt));
    const chests = [...site.blocks.values()].filter(block => block.pool).length;
    console.log(`${site.name}: ${site.size.join(' × ')}, ${site.blocks.size} blocks, ${chests} loot chests`);
}
