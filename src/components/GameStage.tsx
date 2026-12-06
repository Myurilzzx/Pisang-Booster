import { useState } from 'react';
import { APP_POOL, INSTALLED_GAMES, PALETTE } from '../constants';
import type { AdvKey, ModeId, SidebarConfig, TabId, TelemetryState } from '../types';
import { FloatingWindow } from './FloatingWindow';
import { SidebarOverlay } from './SidebarOverlay';

interface GameStageProps {
  serviceEnabled: boolean;
  panelOpen: boolean;
  activeTab: TabId;
  mode: ModeId;
  cfg: SidebarConfig;
  adv: Record<AdvKey, boolean>;
  telemetry: TelemetryState;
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
  onPatchCfg: (patch: Partial<SidebarConfig>) => void;
  onResetCfg: () => void;
}

export function GameStage({
  serviceEnabled,
  panelOpen,
  activeTab,
  mode,
  cfg,
  adv,
  telemetry,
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
  onPatchCfg,
  onResetCfg,
}: GameStageProps) {
  const [score, setScore] = useState(2480);
  const [kills, setKills] = useState(7);
  const [jumping, setJumping] = useState(false);

  const stageW = 400;
  const stageH = 780;
  const scoreTop = cfg.y === 0 && panelOpen && serviceEnabled ? 252 : 20;

  const isRegisteredGame = inGame && games.includes(activeGamePkg);
  const sidebarVisible = isRegisteredGame || cfg.alwaysShow;
  const activeGameName =
    INSTALLED_GAMES.find((g) => g.pkg === activeGamePkg)?.name ?? 'Game Aktif';

  const openAppList = APP_POOL.filter((a) => openWindows[a.id]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 10, alignItems: 'center' }}>
      {/* Context bar mirroring GameDetector + OverlayService foreground detection */}
      <div
        style={{
          width: '100%',
          maxWidth: 400,
          background: PALETTE.BG,
          borderRadius: 18,
          padding: '8px 12px',
          boxShadow: PALETTE.SHADOW,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 8,
          fontSize: 12,
          fontWeight: 600,
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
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
              fontWeight: 600,
              cursor: 'pointer',
            }}
          >
            Di Dalam Game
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
              fontWeight: 600,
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
              fontFamily: 'inherit',
              fontSize: 11,
              fontWeight: 600,
              maxWidth: 150,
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

      {/* 400x780 Game Viewport from Game.dc.html */}
      <div
        className="bb-game-frame"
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
            <svg
              width="400"
              height="780"
              viewBox="0 0 400 780"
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
              <g stroke="#F1F1F6" strokeWidth="2" strokeOpacity=".8">
                <path d="M200 396v14M200 430v14M178 420h14M208 420h14" />
              </g>
              <circle cx="200" cy="420" r="2" fill="#FF4D5E" />
            </svg>

            {/* Score & Kills */}
            <div
              style={{
                position: 'absolute',
                right: 16,
                top: scoreTop,
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'flex-end',
                gap: 4,
                fontSize: 12,
                fontWeight: 700,
                letterSpacing: '.1em',
                transition: 'top 0.15s ease',
              }}
            >
              <span>SKOR {score.toLocaleString('id-ID')}</span>
              <span style={{ color: '#FFD9A0' }}>KILL {kills}</span>
              <span style={{ fontSize: 10, opacity: 0.75, letterSpacing: '0.04em' }}>
                {activeGameName}
              </span>
            </div>

            {/* Health bar */}
            <div
              style={{
                position: 'absolute',
                left: 24,
                bottom: 150,
                width: 150,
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

            {/* Virtual Joystick */}
            <div
              style={{
                position: 'absolute',
                left: 30,
                bottom: 34,
                width: 104,
                height: 104,
                borderRadius: 52,
                border: '2px solid #F1F1F666',
                background: '#00000033',
              }}
            >
              <div
                style={{
                  position: 'absolute',
                  left: 32,
                  top: 32,
                  width: 40,
                  height: 40,
                  borderRadius: 20,
                  background: '#F1F1F699',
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
                right: 30,
                bottom: 60,
                width: 72,
                height: 72,
                borderRadius: 36,
                border: '2px solid #F1F1F699',
                background: '#FF4D5E55',
                color: '#F1F1F6',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 12,
                fontWeight: 700,
                letterSpacing: '.1em',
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
                right: 112,
                bottom: 34,
                width: 48,
                height: 48,
                borderRadius: 24,
                border: '2px solid #F1F1F666',
                background: '#00000033',
                color: '#F1F1F6',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                fontSize: 11,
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
            <div style={{ fontSize: 18, fontWeight: 600 }}>Layar Utama Perangkat</div>
            <div style={{ fontSize: 13, color: PALETTE.SUB, lineHeight: 1.5 }}>
              {cfg.alwaysShow
                ? 'Opsi "Selalu tampil" aktif — sidebar tetap muncul di luar game.'
                : 'Opsi "Selalu tampil" mati — sidebar otomatis sembunyi saat tidak bermain game dari Daftar Game.'}
            </div>
          </div>
        )}

        {/* Active badges for DND / Gesture Lock */}
        {inGame && (adv.dnd || adv.gesture) && (
          <div
            style={{
              position: 'absolute',
              left: 16,
              bottom: 12,
              display: 'flex',
              gap: 6,
              fontSize: 10,
              fontWeight: 600,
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
                DND Aktif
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
                Gestur Terkunci
              </span>
            )}
          </div>
        )}

        {/* Toast feedback */}
        {noteBanner && (
          <div
            style={{
              position: 'absolute',
              left: '50%',
              bottom: 174,
              transform: 'translateX(-50%)',
              background: 'rgba(58, 43, 22, 0.92)',
              color: '#FBF6E8',
              padding: '6px 14px',
              borderRadius: 999,
              fontSize: 12,
              fontWeight: 600,
              whiteSpace: 'nowrap',
              boxShadow: '0 6px 16px rgba(0,0,0,0.3)',
              zIndex: 40,
            }}
          >
            {noteBanner}
          </div>
        )}

        {/* Floating Mini-App Windows */}
        {openAppList.map((app, idx) => (
          <FloatingWindow
            key={app.id}
            appId={app.id}
            title={app.name}
            accent={cfg.acc}
            alpha={cfg.alpha}
            radius={cfg.radius}
            initialX={32 + idx * 24}
            initialY={280 + idx * 28}
            notes={notes}
            onChangeNotes={onChangeNotes}
            onClose={() => onCloseAppWindow(app.id)}
            boundsWidth={stageW}
            boundsHeight={stageH}
          />
        ))}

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
          inGame={isRegisteredGame}
          containerWidth={stageW}
          containerHeight={stageH}
          onTogglePanel={onTogglePanel}
          onSelectTab={onSelectTab}
          onSelectMode={onSelectMode}
          onBoost={onBoost}
          onToggleAdv={onToggleAdv}
          onToggleAppWindow={onToggleAppWindow}
          onRemoveFloatApp={onRemoveFloatApp}
          onAddFloatApp={onAddFloatApp}
          onToggleEditApps={onToggleEditApps}
          onMusicToggle={onMusicToggle}
          onMusicNext={onMusicNext}
          onMusicPrev={onMusicPrev}
          onPatchCfg={onPatchCfg}
          onResetCfg={onResetCfg}
        />
      </div>
    </div>
  );
}
