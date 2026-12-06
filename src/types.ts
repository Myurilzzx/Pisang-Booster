export type ModeId = 'hemat' | 'seimbang' | 'turbo';

export type TabId = 'booster' | 'music' | 'adv' | 'apps' | 'side';

export type AdvKey = 'thermal' | 'pill' | 'dnd' | 'net' | 'ram' | 'gesture';

export interface SidebarConfig {
  side: 'kiri' | 'kanan';
  y: 0 | 1 | 2;
  alpha: number;
  size: number;
  radius: number;
  thermalLimit: number;
  acc: string;
  tabs: {
    booster: boolean;
    music: boolean;
    adv: boolean;
    apps: boolean;
  };
  auto: boolean;
  alwaysShow: boolean;
  handleYRatio?: number | null;
}

export interface PoolApp {
  id: string;
  name: string;
  abbr: string;
  kind: 'mini' | 'sys' | 'pkg';
}

export interface GameEntry {
  pkg: string;
  name: string;
  category: string;
}

export interface Track {
  title: string;
  artist: string;
  dur: number;
  col: string;
}

export interface TelemetryState {
  fps: number;
  cpu: number;
  gpu: number;
  ping: number;
  temp: number;
  hist: number[];
}

export interface ProfileDef {
  id: ModeId;
  name: string;
  title: string;
  desc: string;
  gov: string;
  cpuLittle: number;
  cpuBig: number;
  gpuMax: number;
  fps: number;
  cpu: number;
  gpu: number;
  temp: number;
}
