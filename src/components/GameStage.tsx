import React, { useEffect, useRef, useState } from 'react';
import { APP_POOL, INSTALLED_GAMES, PALETTE, TRACKS } from '../constants';
import type { AdvKey, ModeId, SidebarConfig, TabId, TelemetryState } from '../types';
import { FloatingWindow } from './FloatingWindow';
import { SidebarOverlay } from './SidebarOverlay';

export type GameOrientation = 'portrait' | 'landscape';

interface GameStageProps {
  orientation: GameOrientation;
  onChangeOrientation: (o: GameOrientation) => void;
  serviceEnabled: boolean;
  panelOpen: boolean;
  activeTab: TabId;
  mode: ModeId;
  cfg: SidebarConfig;
  adv: Record<AdvKey, boolean>;
  telemetry: TelemetryState;
  coolingSec: number;
  games: string[];
  floatApps: string[];
  openWindows: Record<string, boolean>;
  editApps: boolean;
  notes: string;
  inGame: boolean;
  activeGamePkg: string;
  noteBanner: string;
  trackIndex: number;
  musicPlaying: boolean;
  musicPos: number;
  eqBars: number[];
  onSetInGame: (v: boolean) => void;
  onSelectActiveGame: (pkg: string) => void;
  onTogglePanel: () => void;
  onSelectTab: (tab: TabId) => void;
  onSelectMode: (mode: ModeId) => void;
  onBoost: () => void;
  onCool: () => void;
  onToggleAdv: (key: AdvKey) => void;
  onToggleAppWindow: (id: string) => void;
  onCloseAppWindow: (id: string) => void;
  onRemoveFloatApp: (id: string) => void;
  onAddFloatApp: () => void;
  onToggleEditApps: () => void;
  onChangeNotes: (v: string) => void;
  onMusicToggle: () => void;
  onMusicNext: () => void;
  onMusicPrev: () => void;
  onSeekMusic: (sec: number) => void;
  onPatchCfg: (patch: Partial<SidebarConfig>) => void;
  onResetCfg: () => void;
}

export function GameStage({
  orientation,
  onChangeOrientation,
  serviceEnabled,
  panelOpen,
  activeTab,
  mode,
  cfg,
  adv,
  telemetry,
  coolingSec,
  games,
  floatApps,
  openWindows,
  editApps,
  notes,
  inGame,
  activeGamePkg,
  noteBanner,
  trackIndex,
  musicPlaying,
  musicPos,
  eqBars,
  onSetInGame,
  onSelectActiveGame,
  onTogglePanel,
  onSelectTab,
  onSelectMode,
  onBoost,
  onCool,
  onToggleAdv,
  onToggleAppWindow,
  onCloseAppWindow,
  onRemoveFloatApp,
  onAddFloatApp,
  onToggleEditApps,
  onChangeNotes,
  onMusicToggle,
  onMusicNext,
  onMusicPrev,
  onSeekMusic,
  onPatchCfg,
  onResetCfg,
}: GameStageProps) {
  const [score, setScore] = useState(2480);
  const [kills, setKills] = useState(7);
  const [jumping, setJumping] = useState(false);
  const [joyOffset, setJoyOffset] = useState<{ x: number; y: number }>({ x: 0, y: 0 });
  const [joyActive, setJoyActive] = useState(false);
  const [windowOrder, setWindowOrder] = useState<string[]>([]);
  const joyDragRef = useRef<{ startX: number; startY: number } | null>(null);

  const isLandscape = orientation === 'landscape';
  const frameRef = useRef<HTMLDivElement | null>(null);
  const [bounds, setBounds] = useState(() => ({
    width: isLandscape ? 752 : 360,
    height: isLandscape ? 330 : 820,
  }));

  useEffect(() => {
    const el = frameRef.current;
    if (!el) return;
    const update = () => {
      setBounds({
        width: el.clientWidth || (isLandscape ? 752 : 360),
        height: el.clientHeight || (isLandscape ? 330 : 820),
      });
    };
    update();
    if (typeof ResizeObserver !== 'undefined') {
      const ro = new ResizeObserver(update);
      ro.observe(el);
      return () => ro.disconnect();
    }
    window.addEventListener('resize', update);
    return () => window.removeEventListener('resize', update);
  }, [isLandscape]);

  const isRegisteredGame = inGame && games.includes(activeGamePkg);
  const sidebarVisible = isRegisteredGame || cfg.alwaysShow;
  const activeGameName =
    INSTALLED_GAMES.find((g) => g.pkg === activeGamePkg)?.name ?? 'Game Aktif';

  // Keep SKOR HUD clear of the sidebar across any screen aspect ratio
  const fitW = (bounds.width - 30) / 240;
  const fitH = (bounds.height - 24) / 178;
  const panelScale = Math.min(cfg.size / 100, Math.max(0.5, Math.min(fitW, fitH)));
  const panelW = 240 * panelScale;
  const panelH = 178 * panelScale;
  const isTopRegion = cfg.handleYRatio != null ? cfg.handleYRatio < 0.35 : cfg.y === 0;
  const hudOpenTop = panelOpen && serviceEnabled && sidebarVisible && isTopRegion;
  const scoreTop = !isLandscape && hudOpenTop ? Math.round(panelH + 20) : 16;
  const scoreRight =
    isLandscape && hudOpenTop && cfg.side === 'kanan'
      ? Math.min(Math.round(bounds.width - 110), Math.round(panelW + 28))
      : 16;

  const openAppList = APP_POOL.filter((a) => openWindows[a.id]);
  const bringWindowToFront = (appId: string) => {
    setWindowOrder((prev) => [...prev.filter((id) => id !== appId), appId]);
  };

  const onJoyDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    joyDragRef.current = { startX: e.clientX, startY: e.clientY };
    setJoyActive(true);
  };

  const onJoyMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!joyDragRef.current) return;
    const dx = e.clientX - joyDragRef.current.startX;
    const dy = e.clientY - joyDragRef.current.startY;
    const maxR = isLandscape ? 20 : 24;
    const dist = Math.hypot(dx, dy);
    if (dist > maxR) {
      const k = maxR / dist;
      setJoyOffset({ x: dx * k, y: dy * k });
    } else {
      setJoyOffset({ x: dx, y: dy });
    }
  };

  const onJoyEnd = () => {
    joyDragRef.current = null;
    setJoyActive(false);
    setJoyOffset({ x: 0, y: 0 });
  };

  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        gap: 10,
        alignItems: 'center',
        maxWidth: '100%',
      }}
    >
      {/* Controls bar: Potret / Lanskap + Lagi Main / Layar Utama + Game picker */}
      <div
        style={{
          width: '100%',
          maxWidth: isLandscape ? 752 : 360,
          background: PALETTE.BG,
          borderRadius: 18,
          padding: '8px 12px',
          boxShadow: PALETTE.SHADOW,
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 8,
          fontSize: 12,
          fontWeight: 700,
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          {(
            [
              ['portrait', 'Potret'],
              ['landscape', 'Lanskap'],
            ] as const
          ).map(([o, label]) => {
            const on = orientation === o;
            return (
              <button
                key={o}
                type="button"
                onClick={() => onChangeOrientation(o)}
                aria-pressed={on}
                style={{
                  border: 0,
                  borderRadius: 10,
                  padding: '5px 10px',
                  background: on ? PALETTE.TEXT : PALETTE.CHIP,
                  color: on ? '#FBF6E8' : PALETTE.SUB,
                  fontSize: 11,
                  fontWeight: 700,
                  cursor: 'pointer',
                }}
              >
                {label}
              </button>
            );
          })}
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <button
            type="button"
            onClick={() => onSetInGame(true)}
            style={{
              border: 0,
              borderRadius: 10,
              padding: '5px 10px',
              background: inGame ? cfg.acc : PALETTE.CHIP,
              color: inGame ? PALETTE.TEXT : PALETTE.SUB,
              fontSize: 11,
              fontWeight: 700,
              cursor: 'pointer',
            }}
          >
            Lagi Main
          </button>
          <button
            type="button"
            onClick={() => onSetInGame(false)}
            style={{
              border: 0,
              borderRadius: 10,
              padding: '5px 10px',
              background: !inGame ? cfg.acc : PALETTE.CHIP,
              color: !inGame ? PALETTE.TEXT : PALETTE.SUB,
              fontSize: 11,
              fontWeight: 700,
              cursor: 'pointer',
            }}
          >
            Layar Utama
          </button>
        </div>

        {inGame && (
          <select
            aria-label="Pilih game aktif"
            value={activeGamePkg}
            onChange={(e) => onSelectActiveGame(e.target.value)}
            style={{
              border: 0,
              borderRadius: 10,
              padding: '5px 8px',
              background: PALETTE.CARD,
              color: PALETTE.TEXT,
              fontSize: 11,
              fontWeight: 700,
              maxWidth: 165,
            }}
          >
            {INSTALLED_GAMES.map((g) => (
              <option key={g.pkg} value={g.pkg}>
                {g.name}
              </option>
            ))}
          </select>
        )}
      </div>

      {/* Portrait (400x780) or Landscape (720x360) Game Viewport */}
      <div
        ref={frameRef}
        className={`bb-game-frame ${
          isLandscape ? 'bb-game-frame--landscape' : 'bb-game-frame--portrait'
        }`}
        style={{
          background: inGame
            ? 'linear-gradient(180deg,#1B2A4A 0%,#3B4E7A 38%,#D98B5F 62%,#2A1F2E 62%,#0E0B14 100%)'
            : 'linear-gradient(180deg,#F5EBD0 0%,#E9DEC0 100%)',
          color: inGame ? '#F1F1F6' : PALETTE.TEXT,
        }}
      >
        {inGame ? (
          <>
            {/* Scenery & Reticle */}
            {isLandscape ? (
              <svg
                width="100%"
                height="100%"
                viewBox="0 0 720 360"
                preserveAspectRatio="xMidYMid slice"
                style={{
                  position: 'absolute',
                  inset: 0,
                  transform: jumping ? 'translateY(10px)' : 'translateY(0)',
                  transition: 'transform 0.18s ease-out',
                }}
                aria-hidden="true"
              >
                <polygon
                  points="0,230 90,175 180,215 290,155 410,210 520,165 630,205 720,180 720,360 0,360"
                  fill="#2A2438"
                />
                <polygon
                  points="0,265 130,220 250,255 380,210 500,250 610,225 720,245 720,360 0,360"
                  fill="#1A1526"
                />
                <circle cx="570" cy="115" r="28" fill="#FFD9A0" fillOpacity=".85" />
                <g
                  transform={`translate(${(joyOffset.x * 0.7).toFixed(1)}, ${(joyOffset.y * 0.7).toFixed(1)})`}
                >
                  <g stroke="#F1F1F6" strokeWidth="2" strokeOpacity=".8">
                    <path d="M360 156v14M360 190v14M338 180h14M368 180h14" />
                  </g>
                  <circle cx="360" cy="180" r="2" fill="#FF4D5E" />
                </g>
              </svg>
            ) : (
              <svg
                width="100%"
                height="100%"
                viewBox="0 0 400 780"
                preserveAspectRatio="xMidYMid slice"
                style={{
                  position: 'absolute',
                  inset: 0,
                  transform: jumping ? 'translateY(14px)' : 'translateY(0)',
                  transition: 'transform 0.18s ease-out',
                }}
                aria-hidden="true"
              >
                <polygon
                  points="0,480 70,400 130,450 210,370 290,440 350,395 400,430 400,780 0,780"
                  fill="#2A2438"
                />
                <polygon
                  points="0,540 90,470 170,520 260,455 340,510 400,480 400,780 0,780"
                  fill="#1A1526"
                />
                <circle cx="320" cy="330" r="34" fill="#FFD9A0" fillOpacity=".85" />
                <g
                  transform={`translate(${(joyOffset.x * 0.7).toFixed(1)}, ${(joyOffset.y * 0.7).toFixed(1)})`}
                >
                  <g stroke="#F1F1F6" strokeWidth="2" strokeOpacity=".8">
                    <path d="M200 396v14M200 430v14M178 420h14M208 420h14" />
                  </g>
                  <circle cx="200" cy="420" r="2" fill="#FF4D5E" />
                </g>
              </svg>
            )}

            {/* Score & Kills */}
            <div
              className="bb-num"
              style={{
                position: 'absolute',
                right: scoreRight,
                top: scoreTop,
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'flex-end',
                gap: 4,
                fontSize: 12,
                fontWeight: 700,
                letterSpacing: '.08em',
                transition: 'top 0.15s ease, right 0.15s ease',
              }}
            >
              <span>SKOR {score.toLocaleString('id-ID')}</span>
              <span style={{ color: '#FFD9A0' }}>KILL {kills}</span>
              <span style={{ fontSize: 10, opacity: 0.78, letterSpacing: '0.03em' }}>
                {activeGameName}
              </span>
            </div>

            {/* Health bar */}
            <div
              style={{
                position: 'absolute',
                left: 24,
                bottom: isLandscape ? 124 : 150,
                width: isLandscape ? 132 : 150,
                height: 8,
                borderRadius: 4,
                background: '#00000066',
              }}
            >
              <div
                style={{
                  width: '72%',
                  height: '100%',
                  borderRadius: 4,
                  background: '#FF4D5E',
                }}
              />
            </div>

            {/* Virtual Joystick (interactive drag + spring-back) */}
            <div
              onPointerDown={onJoyDown}
              onPointerMove={onJoyMove}
              onPointerUp={onJoyEnd}
              onPointerCancel={onJoyEnd}
              aria-label="Joystick analog"
              style={{
                position: 'absolute',
                left: 26,
                bottom: isLandscape ? 24 : 34,
                width: isLandscape ? 88 : 104,
                height: isLandscape ? 88 : 104,
                borderRadius: 52,
                border: '2px solid #F1F1F666',
                background: '#00000033',
                touchAction: 'none',
                cursor: joyActive ? 'grabbing' : 'grab',
              }}
            >
              <div
                style={{
                  position: 'absolute',
                  left: isLandscape ? 26 : 32,
                  top: isLandscape ? 26 : 32,
                  width: isLandscape ? 34 : 40,
                  height: isLandscape ? 34 : 40,
                  borderRadius: 20,
                  background: joyActive ? '#F1F1F6CC' : '#F1F1F699',
                  transform: `translate(${joyOffset.x}px, ${joyOffset.y}px)`,
                  transition: joyActive ? 'none' : 'transform 160ms cubic-bezier(0.22, 1, 0.36, 1)',
                  pointerEvents: 'none',
                }}
              />
            </div>

            {/* Action buttons */}
            <button
              type="button"
              onClick={() => {
                setScore((s) => s + 120);
                setKills((k) => k + 1);
              }}
              style={{
                position: 'absolute',
                right: 26,
                bottom: isLandscape ? 42 : 60,
                width: isLandscape ? 66 : 72,
                height: isLandscape ? 66 : 72,
                borderRadius: 36,
                border: '2px solid #F1F1F699',
                background: '#FF4D5E55',
                color: '#F1F1F6',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 11,
                fontWeight: 700,
                letterSpacing: '.08em',
                cursor: 'pointer',
              }}
            >
              TEMBAK
            </button>

            <button
              type="button"
              onClick={() => {
                setJumping(true);
                window.setTimeout(() => setJumping(false), 220);
              }}
              style={{
                position: 'absolute',
                right: isLandscape ? 102 : 112,
                bottom: isLandscape ? 24 : 34,
                width: isLandscape ? 46 : 48,
                height: isLandscape ? 46 : 48,
                borderRadius: 24,
                border: '2px solid #F1F1F666',
                background: '#00000033',
                color: '#F1F1F6',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 10,
                fontWeight: 700,
                cursor: 'pointer',
              }}
            >
              LOMPAT
            </button>
          </>
        ) : (
          /* Home screen simulation */
          <div
            style={{
              position: 'absolute',
              inset: 0,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'center',
              padding: 28,
              textAlign: 'center',
              gap: 10,
            }}
          >
            <div style={{ fontSize: 18, fontWeight: 800 }}>Layar Utama HP</div>
            <div style={{ fontSize: 13, color: PALETTE.SUB, lineHeight: 1.5, maxWidth: 320 }}>
              {cfg.alwaysShow
                ? 'Opsi "Selalu Muncul" lagi nyala — sidebar tetap nongol di luar game.'
                : 'Opsi "Selalu Muncul" lagi mati — sidebar otomatis ngumpet kalau nggak lagi buka game dari Daftar Game.'}
            </div>
          </div>
        )}

        {/* Active badges for DND / Gesture Lock */}
        {inGame && (adv.dnd || adv.gesture) && (
          <div
            style={{
              position: 'absolute',
              left: isLandscape ? 130 : 16,
              bottom: 12,
              display: 'flex',
              gap: 6,
              fontSize: 10,
              fontWeight: 700,
              opacity: 0.85,
              pointerEvents: 'none',
            }}
          >
            {adv.dnd && (
              <span
                style={{
                  background: 'rgba(0,0,0,0.45)',
                  padding: '2px 8px',
                  borderRadius: 999,
                }}
              >
                DND Nyala
              </span>
            )}
            {adv.gesture && (
              <span
                style={{
                  background: 'rgba(0,0,0,0.45)',
                  padding: '2px 8px',
                  borderRadius: 999,
                }}
              >
                Gestur Dikunci
              </span>
            )}
          </div>
        )}

        {/* Toast feedback */}
        {noteBanner && (
          <div
            className="bb-toast-in"
            style={{
              position: 'absolute',
              left: '50%',
              bottom: isLandscape ? 20 : 174,
              background: 'rgba(58, 43, 22, 0.92)',
              color: '#FBF6E8',
              padding: '6px 14px',
              borderRadius: 999,
              fontSize: 12,
              fontWeight: 700,
              whiteSpace: 'nowrap',
              boxShadow: '0 6px 16px rgba(0,0,0,0.3)',
              zIndex: 40,
            }}
          >
            {noteBanner}
          </div>
        )}

        {/* Floating Mini-App Windows */}
        {openAppList.map((app, idx) => {
          const orderIdx = windowOrder.indexOf(app.id);
          const zIndex = 30 + (orderIdx >= 0 ? orderIdx + 1 : 0);
          return (
            <FloatingWindow
              key={app.id}
              appId={app.id}
              title={app.name}
              accent={cfg.acc}
              alpha={cfg.alpha}
              radius={cfg.radius}
              initialX={Math.round(isLandscape ? bounds.width * 0.32 + idx * 20 : 20 + idx * 20)}
              initialY={Math.round(isLandscape ? 24 + idx * 18 : bounds.height * 0.34 + idx * 24)}
              zIndex={zIndex}
              notes={notes}
              onChangeNotes={onChangeNotes}
              onClose={() => onCloseAppWindow(app.id)}
              onFocus={() => bringWindowToFront(app.id)}
              boundsWidth={bounds.width}
              boundsHeight={bounds.height}
              track={TRACKS[trackIndex]}
              musicPlaying={musicPlaying}
              musicPos={musicPos}
              onMusicToggle={onMusicToggle}
              onMusicPrev={onMusicPrev}
              onMusicNext={onMusicNext}
            />
          );
        })}

        {/* Banana Booster Sidebar Overlay + Pill */}
        <SidebarOverlay
          serviceEnabled={serviceEnabled}
          visible={sidebarVisible}
          panelOpen={panelOpen}
          activeTab={activeTab}
          mode={mode}
          cfg={cfg}
          adv={adv}
          telemetry={telemetry}
          floatApps={floatApps}
          openWindows={openWindows}
          editApps={editApps}
          trackIndex={trackIndex}
          musicPlaying={musicPlaying}
          musicPos={musicPos}
          eqBars={eqBars}
          coolingSec={coolingSec}
          inGame={isRegisteredGame}
          containerWidth={bounds.width}
          containerHeight={bounds.height}
          onTogglePanel={onTogglePanel}
          onSelectTab={onSelectTab}
          onSelectMode={onSelectMode}
          onBoost={onBoost}
          onCool={onCool}
          onToggleAdv={onToggleAdv}
          onToggleAppWindow={(id) => {
            if (!openWindows[id]) bringWindowToFront(id);
            onToggleAppWindow(id);
          }}
          onRemoveFloatApp={onRemoveFloatApp}
          onAddFloatApp={onAddFloatApp}
          onToggleEditApps={onToggleEditApps}
          onMusicToggle={onMusicToggle}
          onMusicNext={onMusicNext}
          onMusicPrev={onMusicPrev}
          onSeekMusic={onSeekMusic}
          onPatchCfg={onPatchCfg}
          onResetCfg={onResetCfg}
        />
      </div>
    </div>
  );
}
