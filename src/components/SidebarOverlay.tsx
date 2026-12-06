import React from 'react';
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
  inGame: boolean;
  containerWidth: number;
  containerHeight: number;
  onTogglePanel: () => void;
  onSelectTab: (tab: TabId) => void;
  onSelectMode: (mode: ModeId) => void;
  onBoost: () => void;
  onToggleAdv: (key: AdvKey) => void;
  onToggleAppWindow: (id: string) => void;
  onRemoveFloatApp: (id: string) => void;
  onAddFloatApp: () => void;
  onToggleEditApps: () => void;
  onMusicToggle: () => void;
  onMusicNext: () => void;
  onMusicPrev: () => void;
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
  inGame,
  containerWidth,
  containerHeight,
  onTogglePanel,
  onSelectTab,
  onSelectMode,
  onBoost,
  onToggleAdv,
  onToggleAppWindow,
  onRemoveFloatApp,
  onAddFloatApp,
  onToggleEditApps,
  onMusicToggle,
  onMusicNext,
  onMusicPrev,
  onPatchCfg,
  onResetCfg,
}: SidebarOverlayProps) {
  if (!serviceEnabled) return null;

  const isLeft = cfg.side === 'kiri';
  const scale = cfg.size / 100;
  const panelW = 372 * scale;
  const panelH = 220 * scale;
  const yt =
    cfg.y === 0
      ? 14
      : cfg.y === 1
      ? Math.round((containerHeight - panelH) / 2)
      : Math.round(containerHeight - panelH - 14);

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
    { id: 'booster', label: 'Banana Booster', icon: <TabBananaIcon /> },
    { id: 'music', label: 'Musik', icon: <TabMusicIcon /> },
    { id: 'adv', label: 'Advanced', icon: <TabAdvIcon /> },
    { id: 'apps', label: 'Aplikasi', icon: <TabAppsIcon /> },
    { id: 'side', label: 'Atur Sidebar', icon: <TabSidebarIcon /> },
  ];

  const visibleTabs = tabMeta.filter((t) => t.id === 'side' || cfg.tabs[t.id]);
  const titleMap: Record<TabId, string> = {
    booster: 'Banana Booster',
    music: 'Musik',
    adv: 'Advanced',
    apps: 'Aplikasi',
    side: 'Atur Sidebar',
  };

  const nextPoolApp = APP_POOL.find((x) => !floatApps.includes(x.id));
  const activeApps = floatApps
    .map((id) => APP_POOL.find((p) => p.id === id))
    .filter((x): x is NonNullable<typeof x> => Boolean(x));
  const openCount = activeApps.filter((a) => openWindows[a.id]).length;

  const handleX = isLeft ? Math.round(4 + panelW) : Math.round(containerWidth - 4 - panelW - 24);
  const handleTop = Math.round(yt + (panelH - 56) / 2);
  const closedTop = yt + 6;
  const showPill = inGame && adv.pill;

  if (!visible) {
    // Even if sidebar hidden outside game, Pill only shows in-game
    return null;
  }

  return (
    <>
      {panelOpen ? (
        <>
          <div
            style={{
              position: 'absolute',
              [isLeft ? 'left' : 'right']: 4,
              top: yt,
              width: 372,
              height: 220,
              borderRadius: cfg.radius,
              overflow: 'hidden',
              opacity: cfg.alpha / 100,
              transform: `scale(${scale})`,
              transformOrigin: isLeft ? 'top left' : 'top right',
              boxShadow: '0 10px 30px rgba(0, 0, 0, 0.4)',
              zIndex: 25,
            }}
          >
            <div
              style={{
                width: 372,
                height: 220,
                padding: 10,
                background: PALETTE.BG,
                color: PALETTE.TEXT,
                display: 'flex',
                gap: 8,
              }}
            >
              {/* Left Vertical Tab Rail */}
              <div
                style={{
                  width: 52,
                  height: 200,
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  gap: 6,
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
                        width: 44,
                        height: 34,
                        border: 0,
                        borderRadius: 14,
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
                  width: 292,
                  height: 200,
                  display: 'flex',
                  flexDirection: 'column',
                  gap: 6,
                }}
              >
                {/* Header */}
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    height: 24,
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <span
                      style={{
                        flex: 'none',
                        width: 22,
                        height: 22,
                        background: PALETTE.PILL,
                        borderRadius: '50%',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                      }}
                    >
                      <BananaLogo size={16} />
                    </span>
                    <h2
                      style={{
                        margin: 0,
                        fontSize: 13,
                        fontWeight: 600,
                        letterSpacing: '0.07em',
                      }}
                    >
                      {titleMap[activeTab].toUpperCase()}
                    </h2>
                  </div>
                  <div
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 5,
                      fontSize: 11,
                      fontWeight: 600,
                      letterSpacing: '0.06em',
                      color: PALETTE.TEXT,
                    }}
                  >
                    <span
                      style={{
                        width: 7,
                        height: 7,
                        borderRadius: 4,
                        background: PALETTE.GREEN_DOT,
                      }}
                    />
                    ON
                  </div>
                </div>

                {/* Tab 1: BOOST */}
                {activeTab === 'booster' && (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 6, height: 170 }}>
                    <div style={{ display: 'flex', gap: 8, height: 120 }}>
                      <div
                        style={{
                          width: 124,
                          background: PALETTE.CARD,
                          borderRadius: 18,
                          padding: '8px 10px',
                          display: 'flex',
                          flexDirection: 'column',
                          justifyContent: 'space-between',
                          boxShadow: PALETTE.SHADOW,
                        }}
                      >
                        <div
                          style={{
                            fontSize: 11,
                            letterSpacing: '0.07em',
                            color: PALETTE.SUB,
                            fontWeight: 600,
                          }}
                        >
                          FPS · LIVE
                        </div>
                        <div
                          style={{
                            fontSize: 48,
                            fontWeight: 600,
                            lineHeight: 1,
                            color: PALETTE.TEXT,
                          }}
                        >
                          {fps}
                        </div>
                        <div style={{ fontSize: 11, color: PALETTE.SUB }}>
                          AVG <b style={{ color: PALETTE.TEXT }}>{avg}</b> · MIN{' '}
                          <b style={{ color: PALETTE.TEXT }}>{min}</b>
                        </div>
                        <svg
                          width="100%"
                          height="16"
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

                      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 6 }}>
                        <div
                          style={{
                            height: 70,
                            background: PALETTE.CARD,
                            borderRadius: 18,
                            padding: '7px 10px',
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
                              }}
                            >
                              <span
                                style={{
                                  fontSize: 11,
                                  letterSpacing: '0.06em',
                                  color: PALETTE.SUB,
                                  fontWeight: 600,
                                }}
                              >
                                CPU
                              </span>
                              <span style={{ fontSize: 15, fontWeight: 600 }}>{cpu}%</span>
                            </div>
                            <div
                              style={{
                                height: 6,
                                borderRadius: 3,
                                background: PALETTE.TRACK_OFF,
                              }}
                            >
                              <div
                                style={{
                                  height: '100%',
                                  borderRadius: 3,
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
                              }}
                            >
                              <span
                                style={{
                                  fontSize: 11,
                                  letterSpacing: '0.06em',
                                  color: PALETTE.SUB,
                                  fontWeight: 600,
                                }}
                              >
                                GPU
                              </span>
                              <span style={{ fontSize: 15, fontWeight: 600 }}>{gpu}%</span>
                            </div>
                            <div
                              style={{
                                height: 6,
                                borderRadius: 3,
                                background: PALETTE.TRACK_OFF,
                              }}
                            >
                              <div
                                style={{
                                  height: '100%',
                                  borderRadius: 3,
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
                            borderRadius: 18,
                            padding: '4px 10px',
                            alignItems: 'center',
                            justifyContent: 'space-between',
                            boxShadow: PALETTE.SHADOW,
                          }}
                        >
                          <div>
                            <div
                              style={{
                                fontSize: 11,
                                letterSpacing: '0.07em',
                                color: PALETTE.SUB,
                                fontWeight: 600,
                              }}
                            >
                              PING
                            </div>
                            <div
                              style={{
                                fontSize: 20,
                                fontWeight: 600,
                                lineHeight: 1.1,
                                color: pingColor,
                              }}
                            >
                              {ping}
                              <span style={{ fontSize: 11, color: PALETTE.SUB }}> ms</span>
                            </div>
                          </div>
                          <div>
                            <div
                              style={{
                                fontSize: 11,
                                letterSpacing: '0.07em',
                                color: PALETTE.SUB,
                                fontWeight: 600,
                              }}
                            >
                              SUHU
                            </div>
                            <div
                              style={{
                                fontSize: 20,
                                fontWeight: 600,
                                lineHeight: 1.1,
                                color: tempColor,
                              }}
                            >
                              {temp}
                              <span style={{ fontSize: 11 }}>°C</span>
                            </div>
                          </div>
                        </div>
                      </div>
                    </div>

                    <div style={{ display: 'flex', gap: 4, marginTop: 'auto' }}>
                      {(['hemat', 'seimbang', 'turbo'] as const).map((k) => {
                        const on = mode === k;
                        return (
                          <button
                            key={k}
                            type="button"
                            onClick={() => onSelectMode(k)}
                            style={{
                              width: 62,
                              height: 44,
                              border: 0,
                              borderRadius: 14,
                              background: on ? acc : PALETTE.CHIP,
                              color: on ? PALETTE.TEXT : PALETTE.SUB,
                              fontSize: 10,
                              fontWeight: 600,
                              cursor: 'pointer',
                              padding: 0,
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
                          flex: 1,
                          height: 44,
                          border: 0,
                          borderRadius: 18,
                          marginLeft: 4,
                          background: acc,
                          color: PALETTE.TEXT,
                          fontSize: 14,
                          fontWeight: 600,
                          letterSpacing: '0.08em',
                          cursor: 'pointer',
                          boxShadow: '0 4px 12px rgba(244,200,50,.45)',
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
                      height: 170,
                      borderRadius: 18,
                      background: PALETTE.CARD,
                      padding: 10,
                      display: 'flex',
                      gap: 12,
                      alignItems: 'center',
                      boxShadow: PALETTE.SHADOW,
                    }}
                  >
                    <VinylDisc
                      accent={acc}
                      trackColor={track.col}
                      spinning={musicPlaying}
                    />
                    <div
                      style={{
                        flex: 1,
                        minWidth: 0,
                        display: 'flex',
                        flexDirection: 'column',
                        gap: 6,
                      }}
                    >
                      <div style={{ minWidth: 0 }}>
                        <div
                          style={{
                            fontSize: 14,
                            fontWeight: 600,
                            lineHeight: '17px',
                            whiteSpace: 'nowrap',
                            overflow: 'hidden',
                            textOverflow: 'ellipsis',
                          }}
                        >
                          {track.title}
                        </div>
                        <div
                          style={{
                            fontSize: 11,
                            lineHeight: '14px',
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
                          height: 24,
                          display: 'flex',
                          alignItems: 'flex-end',
                          gap: 3,
                        }}
                      >
                        {eqBars.map((h, i) => (
                          <span
                            key={i}
                            style={{
                              flex: 1,
                              height: `${h}px`,
                              borderRadius: 2,
                              background: acc,
                              opacity: 0.85,
                              transition: 'height 0.5s',
                            }}
                          />
                        ))}
                      </div>

                      <div>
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
                              width: progW,
                              borderRadius: 2,
                              background: acc,
                            }}
                          />
                        </div>
                        <div
                          style={{
                            display: 'flex',
                            justifyContent: 'space-between',
                            fontSize: 10,
                            lineHeight: '12px',
                            color: PALETTE.SUB,
                            marginTop: 3,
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
                          gap: 16,
                        }}
                      >
                        <button
                          type="button"
                          onClick={onMusicPrev}
                          aria-label="Sebelumnya"
                          style={{
                            width: 32,
                            height: 32,
                            border: 0,
                            borderRadius: 16,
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
                            width="20"
                            height="20"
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
                            width: 40,
                            height: 40,
                            border: 0,
                            borderRadius: 20,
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
                              width="20"
                              height="20"
                              viewBox="0 0 24 24"
                              fill="currentColor"
                              aria-hidden="true"
                            >
                              <rect x="6" y="5" width="4" height="14" rx="1" />
                              <rect x="14" y="5" width="4" height="14" rx="1" />
                            </svg>
                          ) : (
                            <svg
                              width="20"
                              height="20"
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
                            width: 32,
                            height: 32,
                            border: 0,
                            borderRadius: 16,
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
                            width="20"
                            height="20"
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
                  </div>
                )}

                {/* Tab 3: ADV */}
                {activeTab === 'adv' && (
                  <div
                    className="bb-scroll-hidden"
                    style={{
                      height: 170,
                      overflowY: 'auto',
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 4,
                    }}
                  >
                    {ADV_ROWS.map((r) => {
                      const on = adv[r.key];
                      const showPillPreview = r.key === 'pill' && on;
                      const descText =
                        r.key === 'thermal' && on
                          ? `Batas termal ${cfg.thermalLimit}°C, limit lebih lama`
                          : r.desc;
                      return (
                        <button
                          key={r.key}
                          type="button"
                          role="switch"
                          aria-checked={on}
                          onClick={() => onToggleAdv(r.key)}
                          style={{
                            flex: 'none',
                            width: '100%',
                            height: 44,
                            border: 0,
                            borderRadius: 18,
                            background: PALETTE.CARD,
                            color: PALETTE.TEXT,
                            padding: '0 12px',
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'space-between',
                            gap: 8,
                            textAlign: 'left',
                            cursor: 'pointer',
                            boxShadow: PALETTE.SHADOW,
                          }}
                        >
                          <span
                            style={{
                              minWidth: 0,
                              display: 'flex',
                              flexDirection: 'column',
                              gap: 2,
                            }}
                          >
                            <span style={{ fontSize: 13, fontWeight: 600 }}>{r.title}</span>
                            {showPillPreview ? (
                              <span
                                style={{
                                  display: 'inline-flex',
                                  alignSelf: 'flex-start',
                                  gap: 6,
                                  background: PALETTE.TEXT,
                                  borderRadius: 999,
                                  padding: '1px 8px',
                                  fontSize: 11,
                                  fontWeight: 600,
                                }}
                              >
                                <span style={{ color: acc }}>{fps} FPS</span>
                                <span style={{ color: '#F0A04B' }}>{temp}°C</span>
                              </span>
                            ) : (
                              <span
                                style={{
                                  fontSize: 11,
                                  color: PALETTE.SUB,
                                  whiteSpace: 'nowrap',
                                  overflow: 'hidden',
                                  textOverflow: 'ellipsis',
                                }}
                              >
                                {descText}
                              </span>
                            )}
                          </span>
                          <span
                            style={{
                              flex: 'none',
                              width: 40,
                              height: 24,
                              borderRadius: 18,
                              background: on ? acc : PALETTE.BORDER,
                              padding: 3,
                              display: 'flex',
                              justifyContent: on ? 'flex-end' : 'flex-start',
                            }}
                          >
                            <span
                              style={{
                                width: 18,
                                height: 18,
                                borderRadius: 14,
                                background: '#FFFFFF',
                                boxShadow: '0 1px 3px rgba(60,40,10,.3)',
                              }}
                            />
                          </span>
                        </button>
                      );
                    })}
                  </div>
                )}

                {/* Tab 4: APP */}
                {activeTab === 'apps' && (
                  <div
                    style={{
                      height: 170,
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 6,
                    }}
                  >
                    <div
                      className="bb-scroll-hidden"
                      style={{
                        flex: 1,
                        overflowY: 'auto',
                        display: 'grid',
                        gridTemplateColumns: 'repeat(4, minmax(0, 1fr))',
                        gridAutoRows: 72,
                        gap: 6,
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
                              borderRadius: 18,
                              background: PALETTE.CARD,
                              color: PALETTE.SUB,
                              fontSize: 11,
                              display: 'flex',
                              flexDirection: 'column',
                              alignItems: 'center',
                              justifyContent: 'center',
                              gap: 5,
                              cursor: 'pointer',
                              padding: 0,
                              boxShadow: PALETTE.SHADOW,
                            }}
                          >
                            <span
                              style={{
                                width: 36,
                                height: 36,
                                borderRadius: 14,
                                background: isOpen ? acc : PALETTE.CHIP,
                                color: isOpen ? PALETTE.TEXT : PALETTE.SUB,
                                display: 'flex',
                                alignItems: 'center',
                                justifyContent: 'center',
                                fontSize: 14,
                                fontWeight: 600,
                              }}
                            >
                              {a.abbr}
                            </span>
                            {a.name}
                            {editApps && (
                              <span
                                aria-hidden="true"
                                style={{
                                  position: 'absolute',
                                  top: 4,
                                  right: 4,
                                  width: 16,
                                  height: 16,
                                  borderRadius: 12,
                                  background: PALETTE.RED,
                                  color: '#FFFFFF',
                                  fontSize: 13,
                                  lineHeight: '16px',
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
                          borderRadius: 18,
                          background: 'transparent',
                          color: PALETTE.TEXT,
                          fontSize: 11,
                          display: 'flex',
                          flexDirection: 'column',
                          alignItems: 'center',
                          justifyContent: 'center',
                          gap: 5,
                          cursor: nextPoolApp ? 'pointer' : 'default',
                          padding: 0,
                          opacity: nextPoolApp ? 1 : 0.4,
                        }}
                      >
                        <svg
                          width="20"
                          height="20"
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
                          borderRadius: 18,
                          background: editApps ? acc : PALETTE.CHIP,
                          color: editApps ? PALETTE.TEXT : PALETTE.SUB,
                          fontSize: 11,
                          display: 'flex',
                          flexDirection: 'column',
                          alignItems: 'center',
                          justifyContent: 'center',
                          gap: 5,
                          cursor: 'pointer',
                          padding: 0,
                        }}
                      >
                        {editApps ? (
                          <svg
                            width="20"
                            height="20"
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
                            width="20"
                            height="20"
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
                        fontSize: 11,
                        lineHeight: '14px',
                        color: PALETTE.SUB,
                        whiteSpace: 'nowrap',
                        overflow: 'hidden',
                        textOverflow: 'ellipsis',
                      }}
                    >
                      {openCount
                        ? `${openCount} jendela mengambang aktif`
                        : 'Ketuk aplikasi untuk buka jendela mengambang'}
                    </div>
                  </div>
                )}

                {/* Tab 5: ATUR SIDEBAR */}
                {activeTab === 'side' && (
                  <div
                    className="bb-scroll-hidden"
                    style={{
                      height: 170,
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

          {/* Collapse handle button */}
          <button
            type="button"
            onClick={onTogglePanel}
            aria-label="Ciutkan panel"
            style={{
              position: 'absolute',
              left: handleX,
              top: handleTop,
              width: 24,
              height: 56,
              border: 0,
              borderRadius: isLeft ? '0 12px 12px 0' : '12px 0 0 12px',
              background: '#FFFFFF',
              color: PALETTE.TEXT,
              cursor: 'pointer',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              padding: 0,
              boxShadow: '0 4px 12px rgba(0,0,0,0.3)',
              zIndex: 25,
            }}
          >
            <ChevronIcon flip={isLeft ? 1 : -1} />
          </button>
        </>
      ) : (
        /* Collapsed Edge Handle + FPS/Temp Pill */
        <div
          style={{
            position: 'absolute',
            [isLeft ? 'left' : 'right']: 0,
            top: closedTop,
            display: 'flex',
            flexDirection: isLeft ? 'row' : 'row-reverse',
            alignItems: 'center',
            gap: 8,
            zIndex: 25,
          }}
        >
          <button
            type="button"
            onClick={onTogglePanel}
            aria-label="Buka panel Banana Booster"
            style={{
              width: 36,
              height: 52,
              border: 0,
              borderRadius: isLeft ? '0 14px 14px 0' : '14px 0 0 14px',
              background: '#FFFFFF',
              color: PALETTE.TEXT,
              cursor: 'pointer',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              padding: 0,
              boxShadow: '0 4px 14px rgba(0,0,0,0.3)',
            }}
          >
            <BananaLogo size={24} />
          </button>
          {showPill && (
            <span
              style={{
                display: 'inline-flex',
                gap: 8,
                background: 'rgba(58, 43, 22, 0.9)',
                borderRadius: 999,
                padding: '4px 12px',
                fontSize: 13,
                fontWeight: 600,
                pointerEvents: 'none',
              }}
            >
              <span style={{ color: acc }}>{fps} FPS</span>
              <span style={{ color: '#F0A04B' }}>{temp}°C</span>
            </span>
          )}
        </div>
      )}
    </>
  );
}
