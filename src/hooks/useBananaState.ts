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
      const isCooling = Date.now() < coolingUntil;
      const tempTarget = isCooling ? Math.max(42, p.temp - 10) : p.temp + (a.thermal ? 3 : 0);
      const pingTarget = a.net ? 18 : 34;

      const step = (cur: number, t: number, k: number, n: number, lo: number, hi: number) =>
        Math.min(hi, Math.max(lo, cur + (t - cur) * k + (Math.random() - 0.5) * n));

      setTelemetry((prev) => {
        const dip = Math.random() < (a.thermal ? 0.03 : 0.06) ? -p.fps * 0.25 : 0;
        const fps = step(prev.fps, p.fps, 0.25, 14, 20, 240) + dip;
        const temp = step(prev.temp, tempTarget, 0.1, 1.2, 35, 95);

        // Pengaman suhu otomatis dari OverlayService.kt
        const now = Date.now();
        if (
          inGame &&
          a.thermal &&
          temp >= prefs.cfg.thermalLimit &&
          now - lastAutoCoolRef.current > 300_000
        ) {
          lastAutoCoolRef.current = now;
          setCoolingUntil(now + 120_000);
        }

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
  }, [prefs.mode, prefs.adv, prefs.cfg.thermalLimit, musicPlaying, trackIndex, coolingUntil, inGame]);

  const setServiceEnabled = useCallback((enabled: boolean) => {
    setPrefs((prev) => ({ ...prev, serviceEnabled: enabled }));
  }, []);

  const setMode = useCallback(
    (mode: ModeId) => {
      setPrefs((prev) => ({ ...prev, mode }));
      showBanner(`Mode ${PROFILES[mode].title} diterapkan`);
    },
    [showBanner]
  );

  const triggerCool = useCallback(() => {
    setCoolingUntil(Date.now() + 120_000);
    showBanner('Mendinginkan perangkat… 2 menit');
  }, [showBanner]);

  const triggerClearRam = useCallback(() => {
    showBanner('RAM dibersihkan · 2,1 GB bebas');
  }, [showBanner]);

  const triggerBoost = useCallback(() => {
    setTelemetry((prev) => ({
      ...prev,
      fps: Math.min(240, PROFILES[prefs.mode].fps + 6),
      ping: prefs.adv.net ? 14 : 24,
    }));
    showBanner(`Boost ${PROFILES[prefs.mode].name} aktif`);
    if (prefs.cfg.auto) {
      setPanelOpen(false);
    }
  }, [prefs.mode, prefs.adv.net, prefs.cfg.auto, showBanner]);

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
  }, []);

  const toggleAdv = useCallback((key: AdvKey) => {
    setPrefs((prev) => ({
      ...prev,
      adv: {
        ...prev.adv,
        [key]: !prev.adv[key],
      },
    }));
  }, []);

  const setGames = useCallback((games: string[]) => {
    setPrefs((prev) => ({ ...prev, games }));
    if (games.length > 0 && !games.includes(activeGamePkg)) {
      setActiveGamePkg(games[0]);
    }
  }, [activeGamePkg]);

  const setFloatApps = useCallback((floatApps: string[]) => {
    setPrefs((prev) => ({ ...prev, floatApps }));
  }, []);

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

  // Ensure activeTab is always visible when tabs are toggled
  const resolvedTab: TabId =
    activeTab === 'side' || prefs.cfg.tabs[activeTab]
      ? activeTab
      : (['booster', 'music', 'adv', 'apps'] as const).find((k) => prefs.cfg.tabs[k]) ?? 'side';

  return {
    prefs,
    telemetry,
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
    setInGame,
    activeGamePkg,
    setActiveGamePkg,
    noteBanner,
    showBanner,
    trackIndex,
    musicPlaying,
    musicPos,
    eqBars,
    toggleMusicPlay,
    nextTrack,
    prevTrack,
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
