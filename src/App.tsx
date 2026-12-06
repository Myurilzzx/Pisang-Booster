import { useState } from 'react';
import { AppMenu } from './components/AppMenu';
import { GameOrientation, GameStage } from './components/GameStage';
import { BananaLogo } from './components/Icons';
import { APP_POOL, PALETTE } from './constants';
import { useBananaState } from './hooks/useBananaState';

type ViewMode = 'both' | 'app' | 'game';

export function App() {
  const [viewMode, setViewMode] = useState<ViewMode>('both');
  const [orientation, setOrientation] = useState<GameOrientation>('landscape');
  const state = useBananaState();
  const { prefs } = state;

  const handleAddFloatApp = () => {
    const next = APP_POOL.find((x) => !prefs.floatApps.includes(x.id));
    if (next) {
      state.setFloatApps([...prefs.floatApps, next.id]);
    }
  };

  const handleRemoveFloatApp = (id: string) => {
    state.setFloatApps(prefs.floatApps.filter((x) => x !== id));
    state.closeWindow(id);
  };

  return (
    <main className="bb-workspace">
      {/* Top workspace bar */}
      <header className="bb-topbar">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <span
            style={{
              width: 32,
              height: 32,
              borderRadius: '50%',
              background: PALETTE.PILL,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <BananaLogo size={20} />
          </span>
          <div>
            <div style={{ fontSize: 15, fontWeight: 800, letterSpacing: '0.06em' }}>
              BANANA BOOSTER
            </div>
            <div style={{ fontSize: 11, color: PALETTE.SUB, fontWeight: 600 }}>
              Game Turbo &amp; Sidebar Overlay · v0.2.0
            </div>
          </div>
        </div>

        <nav aria-label="Tampilan" style={{ display: 'flex', gap: 4 }}>
          {(
            [
              ['both', 'Semua'],
              ['app', 'Menu App'],
              ['game', 'Simulasi Game'],
            ] as const
          ).map(([id, label]) => {
            const active = viewMode === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => setViewMode(id)}
                aria-pressed={active}
                style={{
                  border: 0,
                  borderRadius: 12,
                  padding: '6px 12px',
                  background: active ? prefs.cfg.acc : PALETTE.CHIP,
                  color: active ? PALETTE.TEXT : PALETTE.SUB,
                  fontSize: 12,
                  fontWeight: 700,
                  cursor: 'pointer',
                }}
              >
                {label}
              </button>
            );
          })}
        </nav>
      </header>

      <section className="bb-stage-grid">
        {(viewMode === 'both' || viewMode === 'app') && (
          <div className="bb-app-frame">
            <AppMenu
              serviceEnabled={prefs.serviceEnabled}
              mode={prefs.mode}
              cfg={prefs.cfg}
              games={prefs.games}
              floatApps={prefs.floatApps}
              noteBanner={state.noteBanner}
              coolingSec={state.coolingSec}
              onToggleService={() => state.setServiceEnabled(!prefs.serviceEnabled)}
              onSelectMode={state.setMode}
              onCool={state.triggerCool}
              onClearRam={state.triggerClearRam}
              onPatchCfg={state.patchCfg}
              onResetCfg={state.resetCfg}
              onSaveGames={state.setGames}
              onSaveFloatApps={state.setFloatApps}
            />
          </div>
        )}

        {(viewMode === 'both' || viewMode === 'game') && (
          <GameStage
            orientation={orientation}
            onChangeOrientation={setOrientation}
            serviceEnabled={prefs.serviceEnabled}
            panelOpen={state.panelOpen}
            activeTab={state.activeTab}
            mode={prefs.mode}
            cfg={prefs.cfg}
            adv={prefs.adv}
            telemetry={state.telemetry}
            coolingSec={state.coolingSec}
            games={prefs.games}
            floatApps={prefs.floatApps}
            openWindows={state.openWindows}
            editApps={state.editApps}
            notes={prefs.notes}
            inGame={state.inGame}
            activeGamePkg={state.activeGamePkg}
            noteBanner={state.noteBanner}
            trackIndex={state.trackIndex}
            musicPlaying={state.musicPlaying}
            musicPos={state.musicPos}
            eqBars={state.eqBars}
            onSetInGame={state.setInGame}
            onSelectActiveGame={state.setActiveGamePkg}
            onTogglePanel={() => state.setPanelOpen((o) => !o)}
            onSelectTab={(tab) => {
              state.setActiveTab(tab);
              state.setEditApps(false);
            }}
            onSelectMode={state.setMode}
            onBoost={state.triggerBoost}
            onCool={state.triggerCool}
            onToggleAdv={state.toggleAdv}
            onToggleAppWindow={state.toggleWindow}
            onCloseAppWindow={state.closeWindow}
            onRemoveFloatApp={handleRemoveFloatApp}
            onAddFloatApp={handleAddFloatApp}
            onToggleEditApps={() => state.setEditApps((e) => !e)}
            onChangeNotes={state.setNotes}
            onMusicToggle={state.toggleMusicPlay}
            onMusicNext={state.nextTrack}
            onMusicPrev={state.prevTrack}
            onSeekMusic={state.seekMusic}
            onPatchCfg={state.patchCfg}
            onResetCfg={state.resetCfg}
          />
        )}
      </section>
    </main>
  );
}

export default App;
