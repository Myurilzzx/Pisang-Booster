import React, { useEffect, useRef, useState } from 'react';
import { ADV_ROWS, APP_POOL, PALETTE, PROFILES, TRACKS } from '../constants';
import type { AdvKey, ModeId, SidebarConfig, TabId, TelemetryState } from '../types';
import {
  BananaLogo,
  ChevronIcon,
  TabAdvIcon,
  TabAppsIcon,
  TabBananaIcon,
  TabMusicIcon,
  TabSidebarIcon,
  VinylDisc,
} from './Icons';
import { SettingsControls } from './SettingsControls';

interface SidebarOverlayProps {
  serviceEnabled: boolean;
  visible: boolean;
  panelOpen: boolean;
  activeTab: TabId;
  mode: ModeId;
  cfg: SidebarConfig;
  adv: Record<AdvKey, boolean>;
  telemetry: TelemetryState;
  floatApps: string[];
  openWindows: Record<string, boolean>;
  editApps: boolean;
  trackIndex: number;
  musicPlaying: boolean;
  musicPos: number;
  eqBars: number[];
  coolingSec: number;
  inGame: boolean;
  containerWidth: number;
  containerHeight: number;
  onTogglePanel: () => void;
  onSelectTab: (tab: TabId) => void;
  onSelectMode: (mode: ModeId) => void;
  onBoost: () => void;
  onCool: () => void;
  onToggleAdv: (key: AdvKey) => void;
  onToggleAppWindow: (id: string) => void;
  onRemoveFloatApp: (id: string) => void;
  onAddFloatApp: () => void;
  onToggleEditApps: () => void;
  onMusicToggle: () => void;
  onMusicNext: () => void;
  onMusicPrev: () => void;
  onSeekMusic: (sec: number) => void;
  onPatchCfg: (patch: Partial<SidebarConfig>) => void;
  onResetCfg: () => void;
}

function formatTime(sec: number): string {
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${m}:${String(s).padStart(2, '0')}`;
}

export function SidebarOverlay({
  serviceEnabled,
  visible,
  panelOpen,
  activeTab,
  mode,
  cfg,
  adv,
  telemetry,
  floatApps,
  openWindows,
  editApps,
  trackIndex,
  musicPlaying,
  musicPos,
  eqBars,
  coolingSec,
  inGame,
  containerWidth,
  containerHeight,
  onTogglePanel,
  onSelectTab,
  onSelectMode,
  onBoost,
  onCool,
  onToggleAdv,
  onToggleAppWindow,
  onRemoveFloatApp,
  onAddFloatApp,
  onToggleEditApps,
  onMusicToggle,
  onMusicNext,
  onMusicPrev,
  onSeekMusic,
  onPatchCfg,
  onResetCfg,
}: SidebarOverlayProps) {
  const [dragTop, setDragTop] = useState<number | null>(null);
  const [handleMinimized, setHandleMinimized] = useState(false);
  const minimizeTimerRef = useRef<number | null>(null);
  const dragRef = useRef<{
    startX: number;
    startY: number;
    origTop: number;
    movedY: boolean;
    swipedOpen: boolean;
  } | null>(null);

  const clearMinimizeTimer = () => {
    if (minimizeTimerRef.current !== null) {
      window.clearTimeout(minimizeTimerRef.current);
      minimizeTimerRef.current = null;
    }
  };

  const scheduleMinimize = (delayMs = 3200) => {
    clearMinimizeTimer();
    setHandleMinimized(false);
    minimizeTimerRef.current = window.setTimeout(() => {
      setHandleMinimized(true);
      minimizeTimerRef.current = null;
    }, delayMs);
  };

  useEffect(() => {
    if (!serviceEnabled || !visible || panelOpen) {
      clearMinimizeTimer();
      setHandleMinimized(false);
      return;
    }
    scheduleMinimize(3200);
    return () => clearMinimizeTimer();
  }, [panelOpen, serviceEnabled, visible, cfg.side, inGame]);

  if (!serviceEnabled || !visible) return null;

  const isLeft = cfg.side === 'kiri';
  const requestedScale = cfg.size / 100;
  const fitW = (containerWidth - 30) / 240;
  const fitH = (containerHeight - 24) / 178;
  const maxFitScale = Math.max(0.5, Math.min(fitW, fitH));
  const scale = Math.min(requestedScale, maxFitScale);
  const panelW = 240 * scale;
  const panelH = 178 * scale;
  const edgePad = Math.min(12, Math.max(6, Math.round(containerHeight * 0.025)));
  const yt =
    cfg.handleYRatio != null
      ? Math.round(edgePad + cfg.handleYRatio * Math.max(0, containerHeight - panelH - edgePad * 2))
      : cfg.y === 0
      ? edgePad
      : cfg.y === 1
      ? Math.round((containerHeight - panelH) / 2)
      : Math.round(containerHeight - panelH - edgePad);

  const fps = Math.round(telemetry.fps);
  const cpu = Math.round(telemetry.cpu);
  const gpu = Math.round(telemetry.gpu);
  const ping = Math.round(telemetry.ping);
  const temp = Math.round(telemetry.temp);
  const hist = telemetry.hist;
  const avg = Math.round(hist.reduce((x, y) => x + y, 0) / hist.length);
  const min = Math.round(Math.min(...hist));

  const lo = Math.min(...hist) - 6;
  const hi = Math.max(...hist) + 6;
  const span = Math.max(1, hi - lo);
  const pts = hist.map(
    (v, i) => `${((i * 268) / 29).toFixed(1)},${(22 - ((v - lo) / span) * 20).toFixed(1)}`
  );
  const linePoints = pts.join(' ');
  const areaPoints = `0,24 ${linePoints} 268,24`;

  const pingColor = ping <= 40 ? PALETTE.GREEN : ping <= 80 ? PALETTE.ORANGE : PALETTE.RED;
  const tempColor = temp < 80 ? PALETTE.ORANGE : PALETTE.RED;

  const acc = cfg.acc;
  const track = TRACKS[trackIndex];
  const progW = `${Math.min(100, (musicPos / track.dur) * 100).toFixed(1)}%`;

  const tabMeta: Array<{ id: TabId; label: string; icon: React.ReactNode }> = [
    { id: 'booster', label: 'Banana Booster', icon: <TabBananaIcon size={14} /> },
    { id: 'music', label: 'Musik', icon: <TabMusicIcon size={14} /> },
    { id: 'adv', label: 'Tambahan', icon: <TabAdvIcon size={14} /> },
    { id: 'apps', label: 'Aplikasi', icon: <TabAppsIcon size={14} /> },
    { id: 'side', label: 'Atur Sidebar', icon: <TabSidebarIcon size={14} /> },
  ];

  const visibleTabs = tabMeta.filter((t) => t.id === 'side' || cfg.tabs[t.id]);
  const titleMap: Record<TabId, string> = {
    booster: 'Banana Booster',
    music: 'Musik',
    adv: 'Tambahan',
    apps: 'Aplikasi',
    side: 'Atur Sidebar',
  };

  const nextPoolApp = APP_POOL.find((x) => !floatApps.includes(x.id));
  const activeApps = floatApps
    .map((id) => APP_POOL.find((p) => p.id === id))
    .filter((x): x is NonNullable<typeof x> => Boolean(x));
  const openCount = activeApps.filter((a) => openWindows[a.id]).length;

  const handleX = isLeft ? Math.round(4 + panelW) : Math.round(containerWidth - 4 - panelW - 18);
  const handleTop = Math.max(4, Math.min(Math.max(4, containerHeight - 44), Math.round(yt + (panelH - 40) / 2)));

  const minClosedTop = Math.min(12, Math.max(6, Math.round(containerHeight * 0.03)));
  const maxClosedTop = Math.max(minClosedTop, containerHeight - 48);
  const defaultClosedTop =
    cfg.handleYRatio != null
      ? Math.round(minClosedTop + cfg.handleYRatio * (maxClosedTop - minClosedTop))
      : Math.max(minClosedTop, Math.min(maxClosedTop, yt + 6));
  const closedTop = dragTop !== null ? dragTop : defaultClosedTop;
  const showPill = inGame && adv.pill;
  const handleOpacity = Math.max(0.32, Math.min(0.76, (cfg.alpha / 100) * 0.68));

  const clampClosedTop = (v: number) => Math.max(minClosedTop, Math.min(maxClosedTop, v));

  const onHandlePointerDown = (e: React.PointerEvent<HTMLButtonElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    dragRef.current = {
      startX: e.clientX,
      startY: e.clientY,
      origTop: closedTop,
      movedY: false,
      swipedOpen: false,
    };
  };

  const onHandlePointerMove = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (!dragRef.current || dragRef.current.swipedOpen) return;
    const dx = e.clientX - dragRef.current.startX;
    const dy = e.clientY - dragRef.current.startY;
    const inward = isLeft ? dx > 10 : dx < -10;
    if (!dragRef.current.movedY && inward && Math.abs(dx) > Math.abs(dy)) {
      dragRef.current.swipedOpen = true;
      clearMinimizeTimer();
      onTogglePanel();
      return;
    }
    if (Math.abs(dy) > 5) {
      if (!dragRef.current.movedY) {
        dragRef.current.movedY = true;
        clearMinimizeTimer();
        setHandleMinimized(false);
      }
      setDragTop(clampClosedTop(Math.round(dragRef.current.origTop + dy)));
    }
  };

  const onHandlePointerUp = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (!dragRef.current) return;
    const { movedY, swipedOpen, origTop, startY } = dragRef.current;
    const finalTop = movedY
      ? clampClosedTop(Math.round(origTop + (e.clientY - startY)))
      : origTop;
    dragRef.current = null;
    setDragTop(null);
    if (swipedOpen) return;
    if (movedY) {
      const ratio =
        maxClosedTop > minClosedTop
          ? (finalTop - minClosedTop) / (maxClosedTop - minClosedTop)
          : 0;
      onPatchCfg({ handleYRatio: Math.max(0, Math.min(1, ratio)) });
      scheduleMinimize(3200);
    } else {
      clearMinimizeTimer();
      onTogglePanel();
    }
  };

  const onHandlePointerCancel = () => {
    dragRef.current = null;
    setDragTop(null);
    scheduleMinimize(3200);
  };

  const slideOffset = isLeft ? -18 : 18;
  const closedOffset = isLeft ? -10 : 10;

  return (
    <>
      {/* Expanded Sidebar Panel + Collapse Handle (smooth open/close transition) */}
      <div
        aria-hidden={!panelOpen}
        style={{
          position: 'absolute',
          inset: 0,
          pointerEvents: panelOpen ? 'auto' : 'none',
          visibility: panelOpen ? 'visible' : 'hidden',
          transition: panelOpen ? 'visibility 0s linear 0s' : 'visibility 0s linear 210ms',
          zIndex: 25,
        }}
      >
        <div
          style={{
            position: 'absolute',
            [isLeft ? 'left' : 'right']: 4,
            top: yt,
            width: 240,
            height: 178,
            borderRadius: Math.max(8, Math.round(cfg.radius * 0.85)),
            overflow: 'hidden',
            opacity: panelOpen ? cfg.alpha / 100 : 0,
            transform: panelOpen
              ? `translateX(0px) scale(${scale})`
              : `translateX(${slideOffset}px) scale(${scale * 0.94})`,
            transformOrigin: isLeft ? 'top left' : 'top right',
            boxShadow: '0 8px 24px rgba(0, 0, 0, 0.36)',
            transition:
              'transform 210ms cubic-bezier(0.22, 1, 0.36, 1), opacity 170ms ease, top 200ms cubic-bezier(0.22, 1, 0.36, 1)',
          }}
        >
            <div
              style={{
                width: 240,
                height: 178,
                padding: 6,
                background: PALETTE.BG,
                color: PALETTE.TEXT,
                display: 'flex',
                gap: 5,
              }}
            >
              {/* Left Vertical Tab Rail */}
              <div
                style={{
                  width: 30,
                  height: 166,
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                }}
              >
                {visibleTabs.map((t) => {
                  const isActive = t.id === activeTab;
                  return (
                    <button
                      key={t.id}
                      type="button"
                      onClick={() => onSelectTab(t.id)}
                      aria-label={t.label}
                      title={t.label}
                      style={{
                        flex: 'none',
                        width: 28,
                        height: 29,
                        border: 0,
                        borderRadius: 9,
                        background: isActive ? acc : 'transparent',
                        color: isActive ? PALETTE.TEXT : PALETTE.SUB,
                        cursor: 'pointer',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        padding: 0,
                      }}
                    >
                      {t.icon}
                    </button>
                  );
                })}
              </div>

              {/* Main Panel Column */}
              <div
                style={{
                  width: 193,
                  height: 166,
                  display: 'flex',
                  flexDirection: 'column',
                  gap: 4,
                }}
              >
                {/* Header */}
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    height: 18,
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 5, minWidth: 0 }}>
                    <span
                      style={{
                        flex: 'none',
                        width: 16,
                        height: 16,
                        background: PALETTE.PILL,
                        borderRadius: '50%',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                      }}
                    >
                      <BananaLogo size={10} />
                    </span>
                    <h2
                      style={{
                        margin: 0,
                        fontSize: 10,
                        fontWeight: 800,
                        letterSpacing: '0.05em',
                        whiteSpace: 'nowrap',
                        overflow: 'hidden',
                        textOverflow: 'ellipsis',
                      }}
                    >
                      {titleMap[activeTab].toUpperCase()}
                    </h2>
                  </div>
                  <div
                    style={{
                      flex: 'none',
                      display: 'flex',
                      alignItems: 'center',
                      gap: 3,
                      fontSize: 8.5,
                      fontWeight: 700,
                      letterSpacing: '0.05em',
                      color: PALETTE.TEXT,
                    }}
                  >
                    <span
                      style={{
                        width: 5,
                        height: 5,
                        borderRadius: 3,
                        background: PALETTE.GREEN_DOT,
                      }}
                    />
                    ON
                  </div>
                </div>

                {/* Active Tab Content */}
                <div key={activeTab} className="bb-tab-in" style={{ height: 144 }}>
                {/* Tab 1: BOOST */}
                {activeTab === 'booster' && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 5, height: 144 }}>
                    <div style={{ display: 'flex', gap: 5, height: 105 }}>
                      <div
                        style={{
                          width: 82,
                          background: PALETTE.CARD,
                          borderRadius: 12,
                          padding: '6px 7px',
                          display: 'flex',
                          flexDirection: 'column',
                          justifyContent: 'space-between',
                          boxShadow: PALETTE.SHADOW,
                        }}
                      >
                        <div
                          style={{
                            fontSize: 8,
                            letterSpacing: '0.05em',
                            color: PALETTE.SUB,
                            fontWeight: 700,
                          }}
                        >
                          FPS · LIVE
                        </div>
                        <div
                          className="bb-num"
                          style={{
                            fontSize: 28,
                            fontWeight: 800,
                            lineHeight: 0.95,
                            color: PALETTE.TEXT,
                          }}
                        >
                          {fps}
                        </div>
                        <div className="bb-num" style={{ fontSize: 7.5, color: PALETTE.SUB, whiteSpace: 'nowrap' }}>
                          AVG <b style={{ color: PALETTE.TEXT }}>{avg}</b> · MIN <b style={{ color: PALETTE.TEXT }}>{min}</b>
                        </div>
                        <svg
                          width="100%"
                          height="14"
                          viewBox="0 0 268 24"
                          preserveAspectRatio="none"
                          style={{ display: 'block' }}
                          aria-hidden="true"
                        >
                          <polygon points={areaPoints} fill={acc} fillOpacity=".35" />
                          <polyline
                            points={linePoints}
                            fill="none"
                            stroke={PALETTE.TEXT}
                            strokeOpacity=".8"
                            strokeWidth="2"
                            strokeLinejoin="round"
                            vectorEffect="non-scaling-stroke"
                          />
                        </svg>
                      </div>

                      <div
                        style={{
                          flex: 1,
                          minWidth: 0,
                          display: 'flex',
                          flexDirection: 'column',
                          gap: 5,
                        }}
                      >
                        <div
                          style={{
                            height: 60,
                            background: PALETTE.CARD,
                            borderRadius: 12,
                            padding: '6px 8px',
                            display: 'flex',
                            flexDirection: 'column',
                            justifyContent: 'space-between',
                            boxShadow: PALETTE.SHADOW,
                          }}
                        >
                          <div>
                            <div
                              style={{
                                display: 'flex',
                                alignItems: 'baseline',
                                justifyContent: 'space-between',
                                marginBottom: 2,
                              }}
                            >
                              <span
                                style={{
                                  fontSize: 8.5,
                                  letterSpacing: '0.05em',
                                  color: PALETTE.SUB,
                                  fontWeight: 700,
                                }}
                              >
                                CPU
                              </span>
                              <span className="bb-num" style={{ fontSize: 10.5, fontWeight: 800 }}>
                                {cpu}%
                              </span>
                            </div>
                            <div
                              style={{
                                height: 4,
                                borderRadius: 2,
                                background: PALETTE.TRACK_OFF,
                              }}
                            >
                              <div
                                style={{
                                  height: '100%',
                                  borderRadius: 2,
                                  width: `${cpu}%`,
                                  background: acc,
                                  transition: 'width 0.3s ease',
                                }}
                              />
                            </div>
                          </div>

                          <div>
                            <div
                              style={{
                                display: 'flex',
                                alignItems: 'baseline',
                                justifyContent: 'space-between',
                                marginBottom: 2,
                              }}
                            >
                              <span
                                style={{
                                  fontSize: 8.5,
                                  letterSpacing: '0.05em',
                                  color: PALETTE.SUB,
                                  fontWeight: 700,
                                }}
                              >
                                GPU
                              </span>
                              <span className="bb-num" style={{ fontSize: 10.5, fontWeight: 800 }}>
                                {gpu}%
                              </span>
                            </div>
                            <div
                              style={{
                                height: 4,
                                borderRadius: 2,
                                background: PALETTE.TRACK_OFF,
                              }}
                            >
                              <div
                                style={{
                                  height: '100%',
                                  borderRadius: 2,
                                  width: `${gpu}%`,
                                  background: PALETTE.GREEN_DOT,
                                  transition: 'width 0.3s ease',
                                }}
                              />
                            </div>
                          </div>
                        </div>

                        <div
                          style={{
                            flex: 1,
                            display: 'flex',
                            background: PALETTE.CARD,
                            borderRadius: 12,
                            padding: '3px 6px',
                            alignItems: 'center',
                            gap: 4,
                            boxShadow: PALETTE.SHADOW,
                          }}
                        >
                          <div style={{ flex: 1, minWidth: 0 }}>
                            <div
                              style={{
                                fontSize: 7.5,
                                letterSpacing: '0.04em',
                                color: PALETTE.SUB,
                                fontWeight: 700,
                              }}
                            >
                              PING
                            </div>
                            <div
                              className="bb-num"
                              style={{
                                fontSize: 13,
                                fontWeight: 800,
                                lineHeight: 1.1,
                                color: pingColor,
                                whiteSpace: 'nowrap',
                              }}
                            >
                              {ping}
                              <span style={{ fontSize: 8, color: PALETTE.SUB }}>ms</span>
                            </div>
                          </div>

                          <div
                            aria-hidden="true"
                            style={{
                              width: 1,
                              height: 22,
                              background: PALETTE.CHIP,
                              flex: 'none',
                            }}
                          />

                          <button
                            type="button"
                            onClick={onCool}
                            aria-pressed={coolingSec > 0}
                            title={
                              coolingSec > 0
                                ? 'Ketuk buat matikan pendinginan'
                                : 'Ketuk buat nyalakan pendinginan'
                            }
                            style={{
                              flex: 1,
                              minWidth: 0,
                              border: 0,
                              borderRadius: 7,
                              padding: '2px 3px',
                              background:
                                coolingSec > 0 ? 'rgba(62, 155, 79, 0.14)' : 'transparent',
                              textAlign: 'left',
                              cursor: 'pointer',
                            }}
                          >
                            <div
                              style={{
                                fontSize: 7.5,
                                letterSpacing: '0.04em',
                                color: coolingSec > 0 ? PALETTE.GREEN : PALETTE.SUB,
                                fontWeight: 700,
                                whiteSpace: 'nowrap',
                              }}
                            >
                              {coolingSec > 0 ? 'ADEM ❄' : 'SUHU'}
                            </div>
                            <div
                              className="bb-num"
                              style={{
                                fontSize: 13,
                                fontWeight: 800,
                                lineHeight: 1.1,
                                color: coolingSec > 0 ? PALETTE.GREEN : tempColor,
                                whiteSpace: 'nowrap',
                              }}
                            >
                              {temp}
                              <span style={{ fontSize: 8 }}>°C</span>
                            </div>
                          </button>
                        </div>
                      </div>
                    </div>

                    <div style={{ display: 'flex', gap: 3, marginTop: 'auto' }}>
                      {(['hemat', 'seimbang', 'turbo'] as const).map((k) => {
                        const on = mode === k;
                        const chipFlex = k === 'seimbang' ? 1.24 : 0.88;
                        return (
                          <button
                            key={k}
                            type="button"
                            onClick={() => onSelectMode(k)}
                            style={{
                              flex: chipFlex,
                              minWidth: 0,
                              height: 34,
                              border: 0,
                              borderRadius: 10,
                              background: on ? acc : PALETTE.CHIP,
                              color: on ? PALETTE.TEXT : PALETTE.SUB,
                              fontSize: 8.2,
                              fontWeight: 700,
                              cursor: 'pointer',
                              padding: '0 2px',
                              whiteSpace: 'nowrap',
                            }}
                          >
                            {PROFILES[k].name}
                          </button>
                        );
                      })}
                      <button
                        type="button"
                        onClick={onBoost}
                        style={{
                          flex: 'none',
                          width: 50,
                          height: 34,
                          border: 0,
                          borderRadius: 10,
                          marginLeft: 1,
                          background: acc,
                          color: PALETTE.TEXT,
                          fontSize: 10,
                          fontWeight: 800,
                          letterSpacing: '0.03em',
                          cursor: 'pointer',
                          boxShadow: '0 3px 10px rgba(244,200,50,.4)',
                        }}
                      >
                        BOOST
                      </button>
                    </div>
                  </div>
                )}

                {/* Tab 2: MUSIK */}
                {activeTab === 'music' && (
                  <div
                    style={{
                      height: 144,
                      borderRadius: 12,
                      background: PALETTE.CARD,
                      padding: '8px 9px',
                      display: 'flex',
                      flexDirection: 'column',
                      justifyContent: 'space-between',
                      boxShadow: PALETTE.SHADOW,
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: 9 }}>
                      <VinylDisc
                        accent={acc}
                        trackColor={track.col}
                        spinning={musicPlaying}
                        size={52}
                      />
                      <div
                        style={{
                          flex: 1,
                          minWidth: 0,
                          display: 'flex',
                          flexDirection: 'column',
                          gap: 4,
                        }}
                      >
                        <div style={{ minWidth: 0 }}>
                          <div
                            style={{
                              fontSize: 11.5,
                              fontWeight: 800,
                              lineHeight: '14px',
                              whiteSpace: 'nowrap',
                              overflow: 'hidden',
                              textOverflow: 'ellipsis',
                            }}
                          >
                            {track.title}
                          </div>
                          <div
                            style={{
                              fontSize: 9.5,
                              lineHeight: '11px',
                              color: PALETTE.SUB,
                              whiteSpace: 'nowrap',
                              overflow: 'hidden',
                              textOverflow: 'ellipsis',
                            }}
                          >
                            {track.artist}
                          </div>
                        </div>

                        <div
                          style={{
                            height: 14,
                            display: 'flex',
                            alignItems: 'flex-end',
                            gap: 2,
                          }}
                        >
                          {eqBars.map((h, i) => (
                            <span
                              key={i}
                              style={{
                                flex: 1,
                                height: `${Math.max(3, Math.round(h * 0.58))}px`,
                                borderRadius: 2,
                                background: acc,
                                opacity: 0.85,
                                transition: 'height 0.5s',
                              }}
                            />
                          ))}
                        </div>
                      </div>
                    </div>

                    <div style={{ width: '100%' }}>
                      <div
                        role="slider"
                        aria-label="Geser posisi lagu"
                        aria-valuemin={0}
                        aria-valuemax={track.dur}
                        aria-valuenow={Math.round(musicPos)}
                        onClick={(e) => {
                          const rect = e.currentTarget.getBoundingClientRect();
                          const ratio = Math.max(
                            0,
                            Math.min(1, (e.clientX - rect.left) / Math.max(1, rect.width))
                          );
                          onSeekMusic(ratio * track.dur);
                        }}
                        style={{
                          padding: '4px 0',
                          cursor: 'pointer',
                        }}
                      >
                        <div
                          style={{
                            height: 5,
                            borderRadius: 3,
                            background: PALETTE.TRACK_OFF,
                            overflow: 'hidden',
                          }}
                        >
                          <div
                            style={{
                              height: '100%',
                              width: progW,
                              borderRadius: 3,
                              background: acc,
                              transition: 'width 120ms linear',
                            }}
                          />
                        </div>
                      </div>
                      <div
                        className="bb-num"
                        style={{
                          display: 'flex',
                          justifyContent: 'space-between',
                          fontSize: 9.5,
                          lineHeight: '11px',
                          color: PALETTE.SUB,
                          marginTop: 2,
                        }}
                      >
                        <span>{formatTime(musicPos)}</span>
                        <span>{formatTime(track.dur)}</span>
                      </div>
                    </div>

                    <div
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        gap: 14,
                      }}
                    >
                      <button
                        type="button"
                        onClick={onMusicPrev}
                        aria-label="Sebelumnya"
                        style={{
                          width: 24,
                          height: 24,
                          border: 0,
                          borderRadius: 12,
                          background: 'transparent',
                          color: PALETTE.TEXT,
                          cursor: 'pointer',
                          padding: 0,
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'center',
                        }}
                      >
                        <svg
                          width="14"
                          height="14"
                          viewBox="0 0 24 24"
                          fill="currentColor"
                          stroke="currentColor"
                          strokeWidth="2"
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          aria-hidden="true"
                        >
                          <path d="M6 5v14" fill="none" />
                          <path d="M19 5v14L9 12z" />
                        </svg>
                      </button>
                      <button
                        type="button"
                        onClick={onMusicToggle}
                        aria-label="Putar atau jeda"
                        style={{
                          width: 30,
                          height: 30,
                          border: 0,
                          borderRadius: 15,
                          background: acc,
                          color: PALETTE.TEXT,
                          cursor: 'pointer',
                          padding: 0,
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'center',
                        }}
                      >
                        {musicPlaying ? (
                          <svg
                            width="14"
                            height="14"
                            viewBox="0 0 24 24"
                            fill="currentColor"
                            aria-hidden="true"
                          >
                            <rect x="6" y="5" width="4" height="14" rx="1" />
                            <rect x="14" y="5" width="4" height="14" rx="1" />
                          </svg>
                        ) : (
                          <svg
                            width="14"
                            height="14"
                            viewBox="0 0 24 24"
                            fill="currentColor"
                            aria-hidden="true"
                          >
                            <path d="M8 5v14l11-7z" />
                          </svg>
                        )}
                      </button>
                      <button
                        type="button"
                        onClick={onMusicNext}
                        aria-label="Berikutnya"
                        style={{
                          width: 24,
                          height: 24,
                          border: 0,
                          borderRadius: 12,
                          background: 'transparent',
                          color: PALETTE.TEXT,
                          cursor: 'pointer',
                          padding: 0,
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'center',
                        }}
                      >
                        <svg
                          width="14"
                          height="14"
                          viewBox="0 0 24 24"
                          fill="currentColor"
                          stroke="currentColor"
                          strokeWidth="2"
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          aria-hidden="true"
                        >
                          <path d="M18 5v14" fill="none" />
                          <path d="M5 5v14l10-7z" />
                        </svg>
                      </button>
                    </div>
                  </div>
                )}

                {/* Tab 3: ADV */}
                {activeTab === 'adv' && (
                  <div
                    className="bb-scroll-hidden"
                    style={{
                      height: 144,
                      overflowY: 'auto',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 4.5,
                    }}
                  >
                    {ADV_ROWS.map((r) => {
                      const on = adv[r.key];
                      const showPillPreview = r.key === 'pill' && on;
                      const isThermal = r.key === 'thermal';
                      const descText = isThermal
                        ? on
                          ? `Limit ${cfg.thermalLimit}°C · Cegah frame drop`
                          : 'Naikkan limit throttling suhu'
                        : r.desc;

                      const stepThermalLimit = (delta: number) => {
                        const next = Math.max(55, Math.min(100, cfg.thermalLimit + delta));
                        onPatchCfg({ thermalLimit: next });
                        if (!on) onToggleAdv('thermal');
                      };

                      return (
                        <div
                          key={r.key}
                          style={{
                            flex: 'none',
                            width: '100%',
                            borderRadius: 11,
                            background: PALETTE.CARD,
                            color: PALETTE.TEXT,
                            padding: isThermal ? '6px 8px' : '0 8px',
                            height: isThermal ? 68 : 45,
                            display: 'flex',
                            flexDirection: 'column',
                            justifyContent: 'center',
                            gap: isThermal ? 4 : 0,
                            boxShadow: PALETTE.SHADOW,
                          }}
                        >
                          <button
                            type="button"
                            role="switch"
                            aria-checked={on}
                            onClick={() => onToggleAdv(r.key)}
                            style={{
                              width: '100%',
                              border: 0,
                              background: 'transparent',
                              color: PALETTE.TEXT,
                              padding: 0,
                              display: 'flex',
                              alignItems: 'center',
                              justifyContent: 'space-between',
                              gap: 6,
                              textAlign: 'left',
                              cursor: 'pointer',
                            }}
                          >
                            <span
                              style={{
                                minWidth: 0,
                                display: 'flex',
                                flexDirection: 'column',
                                gap: 1.5,
                              }}
                            >
                              <span style={{ fontSize: 10.5, fontWeight: 700, lineHeight: '12px' }}>
                                {r.title}
                              </span>
                              {showPillPreview ? (
                                <span
                                  className="bb-num"
                                  style={{
                                    display: 'inline-flex',
                                    alignSelf: 'flex-start',
                                    gap: 5,
                                    background: PALETTE.TEXT,
                                    borderRadius: 999,
                                    padding: '1px 6px',
                                    fontSize: 8.5,
                                    fontWeight: 700,
                                  }}
                                >
                                  <span style={{ color: acc }}>{fps} FPS</span>
                                  <span style={{ color: '#F0A04B' }}>{temp}°C</span>
                                </span>
                              ) : (
                                <span
                                  style={{
                                    fontSize: 8.5,
                                    lineHeight: '10.5px',
                                    color: PALETTE.SUB,
                                    display: '-webkit-box',
                                    WebkitLineClamp: 2,
                                    WebkitBoxOrient: 'vertical',
                                    overflow: 'hidden',
                                  }}
                                >
                                  {descText}
                                </span>
                              )}
                            </span>
                            <span
                              style={{
                                flex: 'none',
                                width: 30,
                                height: 18,
                                borderRadius: 12,
                                background: on ? acc : PALETTE.BORDER,
                                padding: 3,
                                display: 'flex',
                                alignItems: 'center',
                                transition: 'background-color 180ms ease',
                              }}
                            >
                              <span
                                style={{
                                  width: 12,
                                  height: 12,
                                  borderRadius: 8,
                                  background: '#FFFFFF',
                                  boxShadow: '0 1px 3px rgba(60,40,10,.3)',
                                  transform: `translateX(${on ? 12 : 0}px)`,
                                  transition: 'transform 180ms cubic-bezier(0.22, 1, 0.36, 1)',
                                }}
                              />
                            </span>
                          </button>

                          {isThermal && (
                            <div
                              style={{
                                display: 'flex',
                                alignItems: 'center',
                                justifyContent: 'space-between',
                                gap: 6,
                              }}
                            >
                              <span style={{ fontSize: 8.8, fontWeight: 700, color: PALETTE.SUB }}>
                                Limit Thermal+
                              </span>
                              <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
                                <button
                                  type="button"
                                  onClick={() => stepThermalLimit(-5)}
                                  aria-label="Kurangi limit Thermal+"
                                  style={{
                                    width: 20,
                                    height: 18,
                                    border: 0,
                                    borderRadius: 6,
                                    background: PALETTE.CHIP,
                                    color: PALETTE.TEXT,
                                    fontWeight: 700,
                                    fontSize: 11,
                                    lineHeight: '18px',
                                    padding: 0,
                                    cursor: 'pointer',
                                  }}
                                >
                                  −
                                </button>
                                <span
                                  className="bb-num"
                                  style={{
                                    minWidth: 32,
                                    textAlign: 'center',
                                    fontSize: 9.5,
                                    fontWeight: 700,
                                    color: on ? PALETTE.TEXT : PALETTE.SUB,
                                  }}
                                >
                                  {cfg.thermalLimit}°C
                                </span>
                                <button
                                  type="button"
                                  onClick={() => stepThermalLimit(5)}
                                  aria-label="Tambah limit Thermal+"
                                  style={{
                                    width: 20,
                                    height: 18,
                                    border: 0,
                                    borderRadius: 6,
                                    background: acc,
                                    color: PALETTE.TEXT,
                                    fontWeight: 700,
                                    fontSize: 11,
                                    lineHeight: '18px',
                                    padding: 0,
                                    cursor: 'pointer',
                                  }}
                                >
                                  +
                                </button>
                              </div>
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                )}

                {/* Tab 4: APP */}
                {activeTab === 'apps' && (
                  <div
                    style={{
                      height: 144,
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 4,
                    }}
                  >
                    <div
                      className="bb-scroll-hidden"
                      style={{
                        flex: 1,
                        overflowY: 'auto',
                        display: 'grid',
                        gridTemplateColumns: 'repeat(3, minmax(0, 1fr))',
                        gridAutoRows: 60,
                        gap: 5,
                      }}
                    >
                      {activeApps.map((a) => {
                        const isOpen = !!openWindows[a.id];
                        return (
                          <button
                            key={a.id}
                            type="button"
                            onClick={() =>
                              editApps ? onRemoveFloatApp(a.id) : onToggleAppWindow(a.id)
                            }
                            aria-label={
                              editApps
                                ? `Hapus ${a.name}`
                                : `${isOpen ? 'Tutup' : 'Buka'} ${a.name}`
                            }
                            style={{
                              position: 'relative',
                              border: 0,
                              borderRadius: 11,
                              background: PALETTE.CARD,
                              color: PALETTE.SUB,
                              fontSize: 9,
                              fontWeight: 600,
                              display: 'flex',
                              flexDirection: 'column',
                              alignItems: 'center',
                              justifyContent: 'center',
                              gap: 3,
                              cursor: 'pointer',
                              padding: '0 3px',
                              boxShadow: PALETTE.SHADOW,
                            }}
                          >
                            <span
                              style={{
                                width: 26,
                                height: 26,
                                borderRadius: 9,
                                background: isOpen ? acc : PALETTE.CHIP,
                                color: isOpen ? PALETTE.TEXT : PALETTE.SUB,
                                display: 'flex',
                                alignItems: 'center',
                                justifyContent: 'center',
                                fontSize: 10.5,
                                fontWeight: 700,
                              }}
                            >
                              {a.abbr}
                            </span>
                            <span
                              style={{
                                maxWidth: '100%',
                                whiteSpace: 'nowrap',
                                overflow: 'hidden',
                                textOverflow: 'ellipsis',
                              }}
                            >
                              {a.name}
                            </span>
                            {editApps && (
                              <span
                                aria-hidden="true"
                                style={{
                                  position: 'absolute',
                                  top: 3,
                                  right: 3,
                                  width: 13,
                                  height: 13,
                                  borderRadius: 10,
                                  background: PALETTE.RED,
                                  color: '#FFFFFF',
                                  fontSize: 10,
                                  lineHeight: '13px',
                                  textAlign: 'center',
                                }}
                              >
                                −
                              </span>
                            )}
                          </button>
                        );
                      })}

                      <button
                        type="button"
                        onClick={onAddFloatApp}
                        disabled={!nextPoolApp}
                        aria-label="Tambah aplikasi"
                        style={{
                          border: '1.5px dashed #D8CBA3',
                          borderRadius: 11,
                          background: 'transparent',
                          color: PALETTE.TEXT,
                          fontSize: 9,
                          fontWeight: 600,
                          display: 'flex',
                          flexDirection: 'column',
                          alignItems: 'center',
                          justifyContent: 'center',
                          gap: 3,
                          cursor: nextPoolApp ? 'pointer' : 'default',
                          padding: 0,
                          opacity: nextPoolApp ? 1 : 0.4,
                        }}
                      >
                        <svg
                          width="15"
                          height="15"
                          viewBox="0 0 24 24"
                          fill="none"
                          stroke="currentColor"
                          strokeWidth="2.4"
                          strokeLinecap="round"
                          aria-hidden="true"
                        >
                          <path d="M12 5v14M5 12h14" />
                        </svg>
                        Tambah
                      </button>

                      <button
                        type="button"
                        onClick={onToggleEditApps}
                        aria-label={editApps ? 'Selesai mengatur' : 'Atur aplikasi'}
                        style={{
                          border: 0,
                          borderRadius: 11,
                          background: editApps ? acc : PALETTE.CHIP,
                          color: editApps ? PALETTE.TEXT : PALETTE.SUB,
                          fontSize: 9,
                          fontWeight: 600,
                          display: 'flex',
                          flexDirection: 'column',
                          alignItems: 'center',
                          justifyContent: 'center',
                          gap: 3,
                          cursor: 'pointer',
                          padding: 0,
                        }}
                      >
                        {editApps ? (
                          <svg
                            width="15"
                            height="15"
                            viewBox="0 0 24 24"
                            fill="none"
                            stroke="currentColor"
                            strokeWidth="2.4"
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            aria-hidden="true"
                          >
                            <path d="M5 12l5 5L20 7" />
                          </svg>
                        ) : (
                          <svg
                            width="15"
                            height="15"
                            viewBox="0 0 24 24"
                            fill="none"
                            stroke="currentColor"
                            strokeWidth="2"
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            aria-hidden="true"
                          >
                            <path d="M4 20h4L19 9l-4-4L4 16z" />
                          </svg>
                        )}
                        {editApps ? 'Selesai' : 'Atur'}
                      </button>
                    </div>

                    <div
                      style={{
                        fontSize: 8.5,
                        lineHeight: '11px',
                        color: PALETTE.SUB,
                        textAlign: 'center',
                        whiteSpace: 'nowrap',
                        overflow: 'hidden',
                        textOverflow: 'ellipsis',
                      }}
                    >
                      {openCount
                        ? `${openCount} jendela lagi kebuka`
                        : 'Ketuk app buat buka jendela melayang'}
                    </div>
                  </div>
                )}

                {/* Tab 5: ATUR SIDEBAR */}
                {activeTab === 'side' && (
                  <div
                    className="bb-scroll-hidden"
                    style={{
                      height: 144,
                      overflowY: 'auto',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 4,
                    }}
                  >
                    <SettingsControls
                      cfg={cfg}
                      onPatch={onPatchCfg}
                      onReset={onResetCfg}
                      compact={true}
                    />
                  </div>
                )}
                </div>
              </div>
            </div>
          </div>

        {/* Collapse handle button */}
        <button
          type="button"
          tabIndex={panelOpen ? 0 : -1}
          onClick={onTogglePanel}
          aria-label="Ciutkan panel"
          style={{
            position: 'absolute',
            left: handleX,
            top: handleTop,
            width: 18,
            height: 40,
            border: 0,
            borderRadius: isLeft ? '0 9px 9px 0' : '9px 0 0 9px',
            background: '#FFFFFF',
            color: PALETTE.TEXT,
            cursor: 'pointer',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 0,
            boxShadow: '0 3px 10px rgba(0,0,0,0.28)',
            opacity: panelOpen ? 1 : 0,
            transform: panelOpen
              ? 'translateX(0px) scale(1)'
              : `translateX(${slideOffset}px) scale(0.88)`,
            transition:
              'transform 210ms cubic-bezier(0.22, 1, 0.36, 1), opacity 160ms ease, top 200ms cubic-bezier(0.22, 1, 0.36, 1)',
          }}
        >
          <ChevronIcon flip={isLeft ? 1 : -1} size={13} />
        </button>
      </div>

      {/* Collapsed Edge Handle (vertically draggable, edge-hugged, semi-transparent) + FPS/Temp Pill */}
      <div
        aria-hidden={panelOpen}
        style={{
          position: 'absolute',
          [isLeft ? 'left' : 'right']: 0,
          top: closedTop,
          display: 'flex',
          flexDirection: isLeft ? 'row' : 'row-reverse',
          alignItems: 'center',
          gap: 5,
          zIndex: 25,
          pointerEvents: !panelOpen ? 'auto' : 'none',
          visibility: !panelOpen ? 'visible' : 'hidden',
          opacity: !panelOpen ? 1 : 0,
          transform: !panelOpen
            ? 'translateX(0px) scale(1)'
            : `translateX(${closedOffset}px) scale(0.9)`,
          transition:
            dragTop !== null
              ? 'none'
              : 'transform 190ms cubic-bezier(0.22, 1, 0.36, 1), opacity 150ms ease, visibility 190ms, top 180ms cubic-bezier(0.22, 1, 0.36, 1)',
        }}
      >
        <button
          type="button"
          tabIndex={!panelOpen ? 0 : -1}
          className="bb-no-press"
          onPointerDown={onHandlePointerDown}
          onPointerMove={onHandlePointerMove}
          onPointerUp={onHandlePointerUp}
          onPointerCancel={onHandlePointerCancel}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              clearMinimizeTimer();
              onTogglePanel();
            }
          }}
          aria-label="Buka panel Banana Booster (ketuk atau geser ke dalam)"
          title="Ketuk atau geser ke dalam · Geser atas/bawah"
          style={{
            position: 'relative',
            width: 22,
            height: 44,
            border: 0,
            background: 'transparent',
            cursor: dragTop !== null ? 'grabbing' : 'grab',
            touchAction: 'none',
            padding: 0,
            overflow: 'hidden',
          }}
        >
          {/* Minimized slim edge line (like native phone Smart Sidebar) */}
          <span
            aria-hidden="true"
            style={{
              position: 'absolute',
              [isLeft ? 'left' : 'right']: 0,
              top: 2,
              width: 5,
              height: 40,
              borderRadius: isLeft ? '0 999px 999px 0' : '999px 0 0 999px',
              background: 'rgba(255, 248, 225, 0.72)',
              border: `1px solid ${acc}`,
              borderLeftWidth: isLeft ? 0 : 1,
              borderRightWidth: isLeft ? 1 : 0,
              backdropFilter: 'blur(4px)',
              boxShadow: '0 2px 6px rgba(0,0,0,0.22)',
              opacity: handleMinimized && dragTop === null ? 0.92 : 0,
              transition: 'opacity 240ms cubic-bezier(0.22, 1, 0.36, 1)',
              pointerEvents: 'none',
            }}
          />
          {/* Full cream handle pill (visible ~3.2s right after closing or dragging) */}
          <span
            aria-hidden="true"
            style={{
              position: 'absolute',
              inset: '2px 0',
              borderRadius: isLeft ? '0 9px 9px 0' : '9px 0 0 9px',
              background: `rgba(255, 255, 255, ${dragTop !== null ? 0.88 : handleOpacity})`,
              backdropFilter: 'blur(6px)',
              color: PALETTE.TEXT,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              padding: isLeft ? '0 2px 0 0' : '0 0 0 2px',
              boxShadow: '0 3px 10px rgba(0,0,0,0.22)',
              opacity: handleMinimized && dragTop === null ? 0 : 1,
              transform:
                handleMinimized && dragTop === null
                  ? `translateX(${isLeft ? -24 : 24}px)`
                  : 'translateX(0px)',
              transition:
                dragTop !== null
                  ? 'none'
                  : 'transform 240ms cubic-bezier(0.22, 1, 0.36, 1), opacity 220ms ease, background-color 150ms ease',
              pointerEvents: 'none',
            }}
          >
            <BananaLogo size={15} />
          </span>
        </button>
        {showPill && (
          <span
            className="bb-num"
            style={{
              display: 'inline-flex',
              gap: 6,
              background: 'rgba(58, 43, 22, 0.72)',
              backdropFilter: 'blur(4px)',
              borderRadius: 999,
              padding: '3px 8px',
              fontSize: 11,
              fontWeight: 700,
              pointerEvents: 'none',
              transform:
                handleMinimized && dragTop === null
                  ? `translateX(${isLeft ? -14 : 14}px)`
                  : 'translateX(0px)',
              transition: 'transform 240ms cubic-bezier(0.22, 1, 0.36, 1)',
            }}
          >
            <span style={{ color: acc }}>{fps} FPS</span>
            <span style={{ color: '#F0A04B' }}>{temp}°C</span>
          </span>
        )}
      </div>
    </>
  );
}
