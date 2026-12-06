import type { AdvKey, GameEntry, ModeId, PoolApp, ProfileDef, SidebarConfig, Track } from './types';

export const PALETTE = {
  BG: '#FBF6E8',
  TEXT: '#3A2B16',
  SUB: '#7A6A4C',
  CARD: '#FFFFFF',
  CHIP: '#F3ECD6',
  PILL: '#FFF1BF',
  PILL_ALT: '#FFF0B8',
  ACCENT: '#F4C832',
  GREEN: '#3E9B4F',
  GREEN_DOT: '#6DB65B',
  BORDER: '#E3D9BC',
  TRACK_OFF: '#EFE7CE',
  ORANGE: '#D9822B',
  RED: '#D9534F',
  SHADOW: '0 1px 2px rgba(90,65,20,.08), 0 4px 14px rgba(90,65,20,.06)',
} as const;

export const SWATCHES: ReadonlyArray<{ name: string; color: string }> = [
  { name: 'Pisang', color: '#F4C832' },
  { name: 'Daun', color: '#7DBE6A' },
  { name: 'Jeruk', color: '#F2A33A' },
  { name: 'Stroberi', color: '#EC7C9B' },
  { name: 'Blueberry', color: '#7C93F0' },
];

export const PROFILES: Record<ModeId, ProfileDef> = {
  hemat: {
    id: 'hemat',
    name: 'HEMAT',
    title: 'Hemat Daya',
    desc: 'Biar baterai lebih awet',
    gov: 'schedutil',
    cpuLittle: 70,
    cpuBig: 50,
    gpuMax: 50,
    fps: 62,
    cpu: 28,
    gpu: 45,
    temp: 54,
  },
  seimbang: {
    id: 'seimbang',
    name: 'SEIMBANG',
    title: 'Seimbang',
    desc: 'Pas buat harian & main santai',
    gov: 'schedutil',
    cpuLittle: 100,
    cpuBig: 85,
    gpuMax: 85,
    fps: 98,
    cpu: 36,
    gpu: 58,
    temp: 58,
  },
  turbo: {
    id: 'turbo',
    name: 'TURBO',
    title: 'Turbo',
    desc: 'Performa mentok, tutup app latar',
    gov: 'schedutil',
    cpuLittle: 100,
    cpuBig: 100,
    gpuMax: 100,
    fps: 144,
    cpu: 42,
    gpu: 67,
    temp: 62,
  },
};

export const ADV_ROWS: ReadonlyArray<{ key: AdvKey; title: string; desc: string }> = [
  { key: 'thermal', title: 'Thermal+', desc: 'Longgarkan limit panas (butuh root)' },
  { key: 'pill', title: 'Pill FPS & Suhu', desc: 'Info kecil FPS & suhu di atas layar' },
  { key: 'dnd', title: 'Jangan Ganggu', desc: 'Senyapkan notif pas lagi main' },
  { key: 'net', title: 'Prioritas Jaringan', desc: 'Fokusin koneksi Wi-Fi buat game' },
  { key: 'ram', title: 'Auto Bersihkan RAM', desc: 'Bersihin memori otomatis pas masuk game' },
  { key: 'gesture', title: 'Kunci Gestur', desc: 'Biar nggak kepencet keluar pas lagi seru' },
];

export const DEFAULT_ADV: Record<AdvKey, boolean> = {
  thermal: true,
  pill: true,
  dnd: true,
  net: true,
  ram: true,
  gesture: false,
};

export const APP_POOL: PoolApp[] = [
  { id: 'mini:notes', name: 'Catatan', abbr: 'Ct', kind: 'mini' },
  { id: 'mini:calc', name: 'Kalkulator', abbr: 'Kl', kind: 'mini' },
  { id: 'sys:browser', name: 'Browser', abbr: 'Br', kind: 'sys' },
  { id: 'sys:sms', name: 'Pesan', abbr: 'Ps', kind: 'sys' },
  { id: 'sys:music', name: 'Musik', abbr: 'Ms', kind: 'sys' },
  { id: 'sys:recorder', name: 'Perekam', abbr: 'Pr', kind: 'sys' },
];

export const DEFAULT_SIDEBAR_APPS = ['mini:notes', 'mini:calc', 'sys:browser', 'sys:sms'];

export const INSTALLED_GAMES: GameEntry[] = [
  { pkg: 'com.mobile.legends', name: 'Mobile Legends: Bang Bang', category: 'MOBA' },
  { pkg: 'com.tencent.ig', name: 'PUBG Mobile', category: 'Battle Royale' },
  { pkg: 'com.dts.freefireth', name: 'Free Fire', category: 'Battle Royale' },
  { pkg: 'com.miHoYo.GenshinImpact', name: 'Genshin Impact', category: 'RPG' },
  { pkg: 'com.levelinfinite.sgameGlobal', name: 'Honor of Kings', category: 'MOBA' },
  { pkg: 'com.activision.callofduty.shooter', name: 'Call of Duty: Mobile', category: 'FPS' },
  { pkg: 'com.roblox.client', name: 'Roblox', category: 'Sandbox' },
  { pkg: 'jp.konami.pesam', name: 'eFootball', category: 'Olahraga' },
];

export const DEFAULT_GAMES = ['com.mobile.legends', 'com.tencent.ig', 'com.miHoYo.GenshinImpact'];

export const TRACKS: Track[] = [
  { title: 'Neon Drift', artist: 'Kairo Wave', dur: 204, col: '#6DB65B' },
  { title: 'Midnight Sprint', artist: 'Lumen', dur: 178, col: '#E0709A' },
  { title: 'Afterglow', artist: 'Sora Kei', dur: 221, col: '#D9822B' },
];

export const DEFAULT_CFG: SidebarConfig = {
  side: 'kiri',
  y: 0,
  alpha: 80,
  size: 90,
  radius: 16,
  thermalLimit: 75,
  acc: '#F4C832',
  tabs: {
    booster: true,
    music: true,
    adv: true,
    apps: true,
  },
  auto: false,
  alwaysShow: true,
  handleYRatio: null,
};
