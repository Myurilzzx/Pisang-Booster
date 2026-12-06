import { useCallback, useEffect, useRef, useState } from 'react';
import {
  DEFAULT_ADV,
  DEFAULT_CFG,
  DEFAULT_GAMES,
  DEFAULT_SIDEBAR_APPS,
  PROFILES,
  TRACKS,
} from '../constants';
import type { AdvKey, ModeId, SidebarConfig, TabId, TelemetryState } from '../types';

const STORAGE_KEY = 'banana_booster_prefs_v1';

interface PersistedPrefs {
  serviceEnabled: boolean;
  mode: ModeId;
  cfg: SidebarConfig;
  adv: Record<AdvKey, boolean>;
  games: string[];
  floatApps: string[];
  notes: string;
}

function loadPrefs(): PersistedPrefs {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<PersistedPrefs>;
      return {
        serviceEnabled: parsed.serviceEnabled ?? true,
        mode: parsed.mode && parsed.mode in PROFILES ? parsed.mode : 'turbo',
        cfg: {
          ...DEFAULT_CFG,
          ...(parsed.cfg ?? {}),
          tabs: {
            ...DEFAULT_CFG.tabs,
            ...(parsed.cfg?.tabs ?? {}),
          },
        },
        adv: {
          ...DEFAULT_ADV,
          ...(parsed.adv ?? {}),
        },
        games: Array.isArray(parsed.games) ? parsed.games : DEFAULT_GAMES,
        floatApps: Array.isArray(parsed.floatApps) ? parsed.floatApps : DEFAULT_SIDEBAR_APPS,
        notes: typeof parsed.notes === 'string' ? parsed.notes : '',
      };
    }
  } catch {
    // ignore invalid localStorage
  }
  return {
    serviceEnabled: true,
    mode: 'turbo',
    cfg: DEFAULT_CFG,
    adv: DEFAULT_ADV,
    games: DEFAULT_GAMES,
    floatApps: DEFAULT_SIDEBAR_APPS,
    notes: '',
  };
}

function seedHistory(baseFps: number): number[] {
  return Array.from({ length: 30 }, (_, i) => baseFps + Math.sin(i / 2.5) * 8);
}

export function useBananaState() {
  const [prefs, setPrefs] = useState<PersistedPrefs>(loadPrefs);
  const [panelOpen, setPanelOpen] = useState<boolean>(true);
  const [activeTab, setActiveTab] = useState<TabId>('booster');
  const [openWindows, setOpenWindows] = useState<Record<string, boolean>>({});
  const [editApps, setEditApps] = useState<boolean>(false);
  const [inGame, setInGame] = useState<boolean>(true);
  const [activeGamePkg, setActiveGamePkg] = useState<string>(DEFAULT_GAMES[0]);
  const [noteBanner, setNoteBanner] = useState<string>('');
  const [coolingUntil, setCoolingUntil] = useState<number>(0);
  const [coolingSec, setCoolingSec] = useState<number>(0);

  // Music player state
  const [trackIndex, setTrackIndex] = useState<number>(0);
  const [musicPlaying, setMusicPlaying] = useState<boolean>(true);
  const [musicPos, setMusicPos] = useState<number>(72);
  const [eqBars, setEqBars] = useState<number[]>(() => Array(14).fill(8));

  // Telemetry state
  const initialProfile = PROFILES[prefs.mode];
  const [telemetry, setTelemetry] = useState<TelemetryState>(() => ({
    fps: initialProfile.fps,
    cpu: initialProfile.cpu,
    gpu: initialProfile.gpu,
    ping: 18,
    temp: initialProfile.temp,
    hist: seedHistory(initialProfile.fps),
  }));

  const noteTimerRef = useRef<number | null>(null);
  const lastAutoCoolRef = useRef<number>(0);
  const tempRef = useRef<number>(initialProfile.temp);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(prefs));
    } catch {
      // ignore storage quota
    }
  }, [prefs]);

  const showBanner = useCallback((msg: string) => {
    setNoteBanner(msg);
    if (noteTimerRef.current !== null) {
      window.clearTimeout(noteTimerRef.current);
    }
    noteTimerRef.current = window.setTimeout(() => {
      setNoteBanner('');
    }, 2400);
  }, []);

  useEffect(() => {
    return () => {
      if (noteTimerRef.current !== null) {
        window.clearTimeout(noteTimerRef.current);
      }
    };
  }, []);

  // Telemetry + music ticker (600ms matching Landscape.dc.html & Game.dc.html)
  useEffect(() => {
    const id = window.setInterval(() => {
      const p = PROFILES[prefs.mode];
      const a = prefs.adv;
      const now = Date.now();
      const remSec = Math.max(0, Math.ceil((coolingUntil - now) / 1000));
      setCoolingSec(remSec);
      const isCooling = remSec > 0;
      const tempTarget = isCooling ? Math.max(42, p.temp - 10) : p.temp + (a.thermal ? 3 : 0);
      const pingTarget = a.net ? 18 : 34;

      const step = (cur: number, t: number, k: number, n: number, lo: number, hi: number) =>
        Math.min(hi, Math.max(lo, cur + (t - cur) * k + (Math.random() - 0.5) * n));

      // Pengaman suhu otomatis dari OverlayService.kt
      if (
        inGame &&
        prefs.serviceEnabled &&
        a.thermal &&
        tempRef.current >= prefs.cfg.thermalLimit &&
        now - lastAutoCoolRef.current > 300_000
      ) {
        lastAutoCoolRef.current = now;
        setCoolingUntil(now + 120_000);
        setCoolingSec(120);
        showBanner(`Suhu nyentuh ${prefs.cfg.thermalLimit}°C — pendinginan otomatis nyala`);
      }

      setTelemetry((prev) => {
        const dip = Math.random() < (a.thermal ? 0.03 : 0.06) ? -p.fps * 0.25 : 0;
        const fps = step(prev.fps, p.fps, 0.25, 14, 20, 240) + dip;
        const temp = step(prev.temp, tempTarget, 0.1, 1.2, 35, 95);
        tempRef.current = temp;

        return {
          fps,
          cpu: step(prev.cpu, p.cpu, 0.25, 8, 3, 99),
          gpu: step(prev.gpu, p.gpu, 0.25, 8, 3, 99),
          ping: step(prev.ping, pingTarget, 0.2, 6, 6, 120),
          temp,
          hist: [...prev.hist, fps].slice(-30),
        };
      });

      setEqBars(
        Array.from({ length: 14 }, () => (musicPlaying ? 4 + Math.random() * 20 : 3))
      );

      if (musicPlaying) {
        setMusicPos((prevPos) => {
          const dur = TRACKS[trackIndex].dur;
          const nextPos = prevPos + 0.6;
          if (nextPos >= dur) {
            setTrackIndex((ti) => (ti + 1) % TRACKS.length);
            return 0;
          }
          return nextPos;
        });
      }
    }, 600);

    return () => window.clearInterval(id);
  }, [
    prefs.mode,
    prefs.adv,
    prefs.cfg.thermalLimit,
    prefs.serviceEnabled,
    musicPlaying,
    trackIndex,
    coolingUntil,
    inGame,
    showBanner,
  ]);

  const setServiceEnabled = useCallback((enabled: boolean) => {
    setPrefs((prev) => ({ ...prev, serviceEnabled: enabled }));
  }, []);

  const setMode = useCallback(
    (mode: ModeId) => {
      setPrefs((prev) => ({ ...prev, mode }));
      showBanner(`Mode ${PROFILES[mode].title} udah aktif`);
    },
    [showBanner]
  );

  const triggerCool = useCallback(() => {
    if (coolingUntil > Date.now()) {
      lastAutoCoolRef.current = Date.now();
      setCoolingUntil(0);
      setCoolingSec(0);
      showBanner('Mode pendinginan dimatikan');
    } else {
      setCoolingUntil(Date.now() + 120_000);
      setCoolingSec(120);
      showBanner('Lagi dinginin HP… 2 menit');
    }
  }, [coolingUntil, showBanner]);

  const triggerClearRam = useCallback(() => {
    setTelemetry((prev) => ({
      ...prev,
      cpu: Math.max(8, prev.cpu - 12),
    }));
    showBanner('RAM udah lega · 2,1 GB bebas');
  }, [showBanner]);

  const triggerBoost = useCallback(() => {
    setTelemetry((prev) => ({
      ...prev,
      fps: Math.min(240, PROFILES[prefs.mode].fps + 6),
      cpu: Math.max(10, prev.cpu - 6),
      ping: prefs.adv.net ? 14 : 24,
    }));
    showBanner(`Boost ${PROFILES[prefs.mode].name} gas!`);
    if (prefs.cfg.auto) {
      setPanelOpen(false);
    }
  }, [prefs.mode, prefs.adv.net, prefs.cfg.auto, showBanner]);

  const handleSetInGame = useCallback(
    (nextInGame: boolean) => {
      setInGame(nextInGame);
      if (
        nextInGame &&
        prefs.serviceEnabled &&
        prefs.adv.ram &&
        prefs.games.includes(activeGamePkg)
      ) {
        setTelemetry((prev) => ({ ...prev, cpu: Math.max(8, prev.cpu - 10) }));
        showBanner('Auto Bersihkan RAM jalan · 1,8 GB bebas');
      }
    },
    [prefs.serviceEnabled, prefs.adv.ram, prefs.games, activeGamePkg, showBanner]
  );

  const handleSelectActiveGame = useCallback(
    (pkg: string) => {
      setActiveGamePkg(pkg);
      if (inGame && prefs.serviceEnabled && prefs.adv.ram && prefs.games.includes(pkg)) {
        setTelemetry((prev) => ({ ...prev, cpu: Math.max(8, prev.cpu - 10) }));
        showBanner('Auto Bersihkan RAM jalan · 1,8 GB bebas');
      }
    },
    [inGame, prefs.serviceEnabled, prefs.adv.ram, prefs.games, showBanner]
  );

  const patchCfg = useCallback((patch: Partial<SidebarConfig>) => {
    setPrefs((prev) => ({
      ...prev,
      cfg: {
        ...prev.cfg,
        ...patch,
        tabs: patch.tabs ? { ...prev.cfg.tabs, ...patch.tabs } : prev.cfg.tabs,
      },
    }));
  }, []);

  const resetCfg = useCallback(() => {
    setPrefs((prev) => ({
      ...prev,
      cfg: DEFAULT_CFG,
    }));
    showBanner('Tampilan sidebar balik ke setelan awal');
  }, [showBanner]);

  const toggleAdv = useCallback((key: AdvKey) => {
    setPrefs((prev) => ({
      ...prev,
      adv: {
        ...prev.adv,
        [key]: !prev.adv[key],
      },
    }));
  }, []);

  const setGames = useCallback(
    (games: string[]) => {
      setPrefs((prev) => ({ ...prev, games }));
      if (games.length > 0 && !games.includes(activeGamePkg)) {
        setActiveGamePkg(games[0]);
      }
      showBanner(`Daftar game disimpan (${games.length} game)`);
    },
    [activeGamePkg, showBanner]
  );

  const setFloatApps = useCallback(
    (floatApps: string[]) => {
      setPrefs((prev) => ({ ...prev, floatApps }));
      showBanner(`App mengambang disimpan (${floatApps.length} app)`);
    },
    [showBanner]
  );

  const setNotes = useCallback((notes: string) => {
    setPrefs((prev) => ({ ...prev, notes }));
  }, []);

  const toggleWindow = useCallback(
    (appId: string) => {
      setOpenWindows((prev) => ({ ...prev, [appId]: !prev[appId] }));
      if (prefs.cfg.auto) {
        setPanelOpen(false);
      }
    },
    [prefs.cfg.auto]
  );

  const closeWindow = useCallback((appId: string) => {
    setOpenWindows((prev) => ({ ...prev, [appId]: false }));
  }, []);

  const toggleMusicPlay = useCallback(() => {
    setMusicPlaying((p) => !p);
  }, []);

  const nextTrack = useCallback(() => {
    setTrackIndex((i) => (i + 1) % TRACKS.length);
    setMusicPos(0);
  }, []);

  const prevTrack = useCallback(() => {
    setTrackIndex((i) => (i + TRACKS.length - 1) % TRACKS.length);
    setMusicPos(0);
  }, []);

  const seekMusic = useCallback(
    (sec: number) => {
      const dur = TRACKS[trackIndex].dur;
      setMusicPos(Math.max(0, Math.min(dur, sec)));
    },
    [trackIndex]
  );

  // Ensure activeTab is always visible when tabs are toggled
  const resolvedTab: TabId =
    activeTab === 'side' || prefs.cfg.tabs[activeTab]
      ? activeTab
      : (['booster', 'music', 'adv', 'apps'] as const).find((k) => prefs.cfg.tabs[k]) ?? 'side';

  return {
    prefs,
    telemetry,
    coolingSec,
    panelOpen,
    setPanelOpen,
    activeTab: resolvedTab,
    setActiveTab,
    openWindows,
    toggleWindow,
    closeWindow,
    editApps,
    setEditApps,
    inGame,
    setInGame: handleSetInGame,
    activeGamePkg,
    setActiveGamePkg: handleSelectActiveGame,
    noteBanner,
    showBanner,
    trackIndex,
    musicPlaying,
    musicPos,
    eqBars,
    toggleMusicPlay,
    nextTrack,
    prevTrack,
    seekMusic,
    setServiceEnabled,
    setMode,
    triggerCool,
    triggerClearRam,
    triggerBoost,
    patchCfg,
    resetCfg,
    toggleAdv,
    setGames,
    setFloatApps,
    setNotes,
  };
}
