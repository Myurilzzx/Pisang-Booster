import { useState } from 'react';
import { APP_POOL, INSTALLED_GAMES, PALETTE, PROFILES } from '../constants';
import type { ModeId, SidebarConfig } from '../types';
import { BananaLogo, ChevronIcon, ModeSvg } from './Icons';
import { SettingsControls } from './SettingsControls';

interface AppMenuProps {
  serviceEnabled: boolean;
  mode: ModeId;
  cfg: SidebarConfig;
  games: string[];
  floatApps: string[];
  noteBanner: string;
  coolingSec: number;
  onToggleService: () => void;
  onSelectMode: (mode: ModeId) => void;
  onCool: () => void;
  onClearRam: () => void;
  onPatchCfg: (patch: Partial<SidebarConfig>) => void;
  onResetCfg: () => void;
  onSaveGames: (games: string[]) => void;
  onSaveFloatApps: (apps: string[]) => void;
}

export function AppMenu({
  serviceEnabled,
  mode,
  cfg,
  games,
  floatApps,
  noteBanner,
  coolingSec,
  onToggleService,
  onSelectMode,
  onCool,
  onClearRam,
  onPatchCfg,
  onResetCfg,
  onSaveGames,
  onSaveFloatApps,
}: AppMenuProps) {
  const [page, setPage] = useState<'home' | 'sidebar'>('home');
  const [pickerModal, setPickerModal] = useState<'games' | 'floatApps' | null>(null);
  const [draftGames, setDraftGames] = useState<string[]>(games);
  const [draftApps, setDraftApps] = useState<string[]>(floatApps);

  const pvBoxW = 72;
  const pvBoxH = 164;
  const pvInnerW = pvBoxW - 4;
  const pvInnerH = pvBoxH - 4;
  const pvW = Math.round((pvInnerW * 0.65 * cfg.size) / 100);
  const pvH = Math.round((pvInnerH * 0.21 * cfg.size) / 100);
  const pvR = Math.round(cfg.radius / 5);
  const pvAlpha = cfg.alpha / 100;
  const pvLeft = cfg.side === 'kiri' ? 1 : pvInnerW - 1 - pvW;
  const pvTop =
    cfg.handleYRatio != null
      ? Math.round(5 + cfg.handleYRatio * Math.max(0, pvInnerH - pvH - 10))
      : cfg.y === 0
      ? 5
      : cfg.y === 1
      ? Math.round((pvInnerH - pvH) / 2)
      : Math.round(pvInnerH - pvH - 5);
  const yLabel =
    cfg.handleYRatio != null
      ? `Kustom (${Math.round(cfg.handleYRatio * 100)}%)`
      : ['Atas', 'Tengah', 'Bawah'][cfg.y];
  const pvText = [
    cfg.side === 'kiri' ? 'Kiri' : 'Kanan',
    yLabel,
    `${cfg.alpha}%`,
    `Ukuran ${cfg.size}%`,
  ].join(' · ');

  const coolCountdown = `${Math.floor(coolingSec / 60)}:${String(coolingSec % 60).padStart(2, '0')}`;

  const modeCards: Array<{
    id: string;
    title: string;
    desc: string;
    icon: string;
    isMode: boolean;
  }> = [
    {
      id: 'hemat',
      title: PROFILES.hemat.title,
      desc: PROFILES.hemat.desc,
      icon: 'M9 3h6v2h2v16H7V5h2zM12 10v6M9 13h6',
      isMode: true,
    },
    {
      id: 'seimbang',
      title: PROFILES.seimbang.title,
      desc: PROFILES.seimbang.desc,
      icon: 'M4 7h9M17 7h3M4 17h3M11 17h9',
      isMode: true,
    },
    {
      id: 'turbo',
      title: PROFILES.turbo.title,
      desc: PROFILES.turbo.desc,
      icon: 'M13 2 4 14h7l-1 8 9-12h-7z',
      isMode: true,
    },
    {
      id: 'dingin',
      title: 'Pendinginan',
      desc:
        coolingSec > 0
          ? `Aktif · sisa ${coolCountdown} · Ketuk buat matikan`
          : 'Turunin suhu HP selama 2 menit',
      icon: 'M12 2v20M3.3 7l17.4 10M3.3 17 20.7 7',
      isMode: false,
    },
    {
      id: 'reset',
      title: 'Bersihkan RAM',
      desc: 'Tutup app latar biar nggak nge-lag',
      icon: 'M20 12a8 8 0 1 1-2.3-5.7M20 4v5h-5',
      isMode: false,
    },
  ];

  const openGamesModal = () => {
    setDraftGames(games);
    setPickerModal('games');
  };

  const openAppsModal = () => {
    setDraftApps(floatApps);
    setPickerModal('floatApps');
  };

  return (
    <div
      style={{
        width: '100%',
        padding: 16,
        background: PALETTE.BG,
        color: PALETTE.TEXT,
        display: 'flex',
        flexDirection: 'column',
        gap: 12,
        position: 'relative',
      }}
    >
      {/* Header */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        {page === 'home' ? (
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span
              style={{
                flex: 'none',
                width: 36,
                height: 36,
                background: PALETTE.PILL,
                borderRadius: '50%',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              <BananaLogo size={23} />
            </span>
            <h1 style={{ margin: 0, fontSize: 16, fontWeight: 800, letterSpacing: '0.06em' }}>
              BANANA BOOSTER
            </h1>
          </div>
        ) : (
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <button
              type="button"
              onClick={() => setPage('home')}
              aria-label="Kembali ke menu utama"
              style={{
                border: 0,
                background: PALETTE.CARD,
                color: PALETTE.TEXT,
                height: 34,
                padding: '0 12px 0 8px',
                borderRadius: 12,
                display: 'flex',
                alignItems: 'center',
                gap: 4,
                fontSize: 13,
                fontWeight: 700,
                cursor: 'pointer',
                boxShadow: PALETTE.SHADOW,
              }}
            >
              <ChevronIcon size={16} strokeWidth={2.4} />
              Kembali
            </button>
            <h1 style={{ margin: 0, fontSize: 15, fontWeight: 800, letterSpacing: '0.04em' }}>
              ATUR SIDEBAR
            </h1>
          </div>
        )}

        <button
          type="button"
          onClick={onToggleService}
          aria-pressed={serviceEnabled}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 6,
            fontSize: 12,
            fontWeight: 700,
            letterSpacing: '0.06em',
            color: serviceEnabled ? PALETTE.TEXT : PALETTE.SUB,
            background: serviceEnabled ? '#FFFFFF' : PALETTE.CHIP,
            border: 0,
            borderRadius: 999,
            padding: '5px 10px',
            cursor: 'pointer',
            boxShadow: PALETTE.SHADOW,
          }}
        >
          <span
            style={{
              width: 8,
              height: 8,
              borderRadius: 4,
              background: serviceEnabled ? PALETTE.GREEN_DOT : PALETTE.SUB,
            }}
          />
          {serviceEnabled ? 'ON' : 'OFF'}
        </button>
      </div>

      {page === 'home' ? (
        <div key="home" className="bb-tab-in" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {/* Status Cards */}
          <div style={{ display: 'flex', gap: 10 }}>
            <div
              style={{
                flex: 1,
                background: PALETTE.CARD,
                borderRadius: 20,
                padding: '12px 14px',
                boxShadow: PALETTE.SHADOW,
              }}
            >
              <div style={{ fontSize: 12, color: PALETTE.SUB }}>Status Layanan</div>
              <div
                style={{
                  fontSize: 16,
                  fontWeight: 800,
                  color: serviceEnabled ? PALETTE.TEXT : PALETTE.SUB,
                }}
              >
                {serviceEnabled ? 'AKTIF' : 'MATI'}
              </div>
            </div>
            <div
              style={{
                flex: 1,
                background: PALETTE.CARD,
                borderRadius: 20,
                padding: '12px 14px',
                boxShadow: PALETTE.SHADOW,
              }}
            >
              <div style={{ fontSize: 12, color: PALETTE.SUB }}>Mode Aktif</div>
              <div style={{ fontSize: 16, fontWeight: 800, color: PALETTE.GREEN }}>
                {PROFILES[mode].title}
              </div>
            </div>
          </div>

          {/* Start/Stop Sidebar button */}
          <button
            type="button"
            onClick={onToggleService}
            style={{
              width: '100%',
              minHeight: 44,
              border: 0,
              borderRadius: 18,
              background: serviceEnabled ? PALETTE.CHIP : cfg.acc,
              color: PALETTE.TEXT,
              fontSize: 13,
              fontWeight: 700,
              letterSpacing: '0.05em',
              cursor: 'pointer',
              boxShadow: PALETTE.SHADOW,
            }}
          >
            {serviceEnabled ? 'MATIKAN SIDEBAR' : 'NYALAKAN SIDEBAR'}
          </button>

          {/* Hint / Feedback line */}
          <div
            style={{
              fontSize: 12,
              fontWeight: 700,
              color: noteBanner ? PALETTE.TEXT : PALETTE.SUB,
              textAlign: 'center',
              minHeight: 16,
            }}
          >
            {noteBanner || 'Pilih mode performa di bawah'}
          </div>

          {/* Mode & Action Cards */}
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {modeCards.map((m) => {
              const on = m.isMode && m.id === mode;
              const isCoolingActive = m.id === 'dingin' && coolingSec > 0;
              const highlighted = on || isCoolingActive;
              return (
                <button
                  key={m.id}
                  type="button"
                  onClick={() => {
                    if (m.isMode) onSelectMode(m.id as ModeId);
                    else if (m.id === 'dingin') onCool();
                    else onClearRam();
                  }}
                  aria-pressed={m.isMode ? on : isCoolingActive ? true : undefined}
                  style={{
                    width: '100%',
                    minHeight: 58,
                    border: 0,
                    borderRadius: 20,
                    background: highlighted ? PALETTE.PILL_ALT : PALETTE.CARD,
                    boxShadow: on
                      ? `inset 0 0 0 2px ${cfg.acc}, ${PALETTE.SHADOW}`
                      : isCoolingActive
                      ? `inset 0 0 0 2px ${PALETTE.GREEN}, ${PALETTE.SHADOW}`
                      : PALETTE.SHADOW,
                    color: PALETTE.TEXT,
                    padding: '0 14px',
                    display: 'flex',
                    alignItems: 'center',
                    gap: 14,
                    textAlign: 'left',
                    cursor: 'pointer',
                  }}
                >
                  <ModeSvg
                    path={m.icon}
                    color={isCoolingActive ? PALETTE.GREEN : highlighted ? PALETTE.TEXT : PALETTE.SUB}
                  />
                  <span
                    style={{
                      flex: 1,
                      minWidth: 0,
                      display: 'flex',
                      flexDirection: 'column',
                      gap: 2,
                    }}
                  >
                    <span style={{ fontSize: 15, fontWeight: 700 }}>{m.title}</span>
                    <span style={{ fontSize: 12, color: PALETTE.SUB }}>{m.desc}</span>
                  </span>
                  {isCoolingActive ? (
                    <span
                      style={{
                        flex: 'none',
                        fontSize: 10,
                        fontWeight: 800,
                        letterSpacing: '0.04em',
                        color: '#FFFFFF',
                        background: PALETTE.GREEN,
                        padding: '4px 8px',
                        borderRadius: 999,
                      }}
                    >
                      MATIKAN
                    </span>
                  ) : (
                    <svg
                      width="22"
                      height="22"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke={on ? PALETTE.TEXT : PALETTE.SUB}
                      strokeWidth="2.4"
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      aria-hidden="true"
                      style={{ flex: 'none' }}
                    >
                      <path d={on ? 'M5 12l5 5L20 7' : 'M9 6l6 6-6 6'} />
                    </svg>
                  )}
                </button>
              );
            })}
          </div>

          {/* Menu entries: Daftar Game, App Mengambang, Atur Sidebar */}
          <button
            type="button"
            onClick={openGamesModal}
            style={{
              width: '100%',
              background: PALETTE.CARD,
              borderRadius: 20,
              border: 0,
              color: PALETTE.TEXT,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              minHeight: 50,
              padding: '0 14px',
              fontSize: 14,
              fontWeight: 700,
              cursor: 'pointer',
              boxShadow: PALETTE.SHADOW,
            }}
          >
            <span style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
              <svg
                width="22"
                height="22"
                viewBox="0 0 24 24"
                fill="none"
                stroke={PALETTE.SUB}
                strokeWidth="2"
                strokeLinecap="round"
                strokeLinejoin="round"
                aria-hidden="true"
              >
                <path d="M4 7h16M4 12h16M4 17h10" />
              </svg>
              <span>Daftar Game ({games.length})</span>
            </span>
            <svg
              width="20"
              height="20"
              viewBox="0 0 24 24"
              fill="none"
              stroke={PALETTE.SUB}
              strokeWidth="2.4"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <path d="M9 6l6 6-6 6" />
            </svg>
          </button>

          <button
            type="button"
            onClick={openAppsModal}
            style={{
              width: '100%',
              background: PALETTE.CARD,
              borderRadius: 20,
              border: 0,
              color: PALETTE.TEXT,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              minHeight: 50,
              padding: '0 14px',
              fontSize: 14,
              fontWeight: 700,
              cursor: 'pointer',
              boxShadow: PALETTE.SHADOW,
            }}
          >
            <span style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
              <svg
                width="22"
                height="22"
                viewBox="0 0 24 24"
                fill="none"
                stroke={PALETTE.SUB}
                strokeWidth="2"
                aria-hidden="true"
              >
                <rect x="4" y="4" width="6" height="6" rx="1.5" />
                <rect x="14" y="4" width="6" height="6" rx="1.5" />
                <rect x="4" y="14" width="6" height="6" rx="1.5" />
                <rect x="14" y="14" width="6" height="6" rx="1.5" />
              </svg>
              <span>App Mengambang ({floatApps.length})</span>
            </span>
            <svg
              width="20"
              height="20"
              viewBox="0 0 24 24"
              fill="none"
              stroke={PALETTE.SUB}
              strokeWidth="2.4"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <path d="M9 6l6 6-6 6" />
            </svg>
          </button>

          {/* Atur Sidebar button -> opens dedicated tab/sub-page */}
          <button
            type="button"
            onClick={() => setPage('sidebar')}
            style={{
              width: '100%',
              background: PALETTE.CARD,
              borderRadius: 20,
              border: 0,
              color: PALETTE.TEXT,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              minHeight: 56,
              padding: '8px 14px',
              cursor: 'pointer',
              boxShadow: PALETTE.SHADOW,
              textAlign: 'left',
            }}
          >
            <span style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
              <svg
                width="22"
                height="22"
                viewBox="0 0 24 24"
                fill="none"
                stroke={PALETTE.SUB}
                strokeWidth="2"
                strokeLinecap="round"
                aria-hidden="true"
              >
                <rect x="4" y="5" width="16" height="14" rx="2" />
                <path d="M15 5v14" />
              </svg>
              <span style={{ display: 'flex', flexDirection: 'column', gap: 1 }}>
                <span style={{ fontSize: 14, fontWeight: 700 }}>Atur Sidebar</span>
                <span style={{ fontSize: 11, color: PALETTE.SUB, fontWeight: 500 }}>
                  {pvText}
                </span>
              </span>
            </span>
            <svg
              width="20"
              height="20"
              viewBox="0 0 24 24"
              fill="none"
              stroke={PALETTE.SUB}
              strokeWidth="2.4"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <path d="M9 6l6 6-6 6" />
            </svg>
          </button>
        </div>
      ) : (
        /* Dedicated Atur Sidebar tab/page */
        <div key="sidebar" className="bb-tab-in" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div
            style={{
              display: 'flex',
              gap: 16,
              alignItems: 'center',
              background: PALETTE.CARD,
              borderRadius: 20,
              padding: 14,
              boxShadow: PALETTE.SHADOW,
            }}
          >
            <div
              style={{
                flex: 'none',
                position: 'relative',
                width: pvBoxW,
                height: pvBoxH,
                borderRadius: 18,
                border: `2px solid ${PALETTE.BORDER}`,
                background: 'linear-gradient(#1B2A4A,#3B4E7A 40%,#1A1526 40%)',
                overflow: 'hidden',
              }}
            >
              <div
                style={{
                  position: 'absolute',
                  left: pvLeft,
                  top: pvTop,
                  width: pvW,
                  height: pvH,
                  borderRadius: pvR,
                  background: PALETTE.TEXT,
                  opacity: pvAlpha,
                  boxShadow: `inset 0 0 0 1.5px ${cfg.acc}`,
                  transition: 'all 0.15s ease',
                }}
              />
            </div>
            <div style={{ fontSize: 12, color: PALETTE.SUB, lineHeight: 1.6 }}>
              <div style={{ letterSpacing: '0.08em', fontWeight: 800, color: PALETTE.TEXT }}>
                PRATINJAU
              </div>
              {pvText}
            </div>
          </div>

          <SettingsControls
            cfg={cfg}
            onPatch={onPatchCfg}
            onReset={onResetCfg}
            includeAlwaysShow={true}
          />
        </div>
      )}

      {/* Picker Modal */}
      {pickerModal && (
        <div
          role="dialog"
          aria-modal="true"
          className="bb-fade-in"
          style={{
            position: 'fixed',
            inset: 0,
            background: 'rgba(58, 43, 22, 0.45)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 16,
            zIndex: 100,
          }}
          onClick={() => setPickerModal(null)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="bb-pop-in"
            style={{
              width: '100%',
              maxWidth: 340,
              background: PALETTE.BG,
              borderRadius: 24,
              padding: 18,
              boxShadow: '0 16px 40px rgba(58,43,22,0.28)',
              display: 'flex',
              flexDirection: 'column',
              gap: 12,
              maxHeight: '80vh',
            }}
          >
            <h2 style={{ margin: 0, fontSize: 16, fontWeight: 800 }}>
              {pickerModal === 'games' ? 'Daftar Game' : 'App Mengambang'}
            </h2>
            <div
              className="bb-scroll-hidden"
              style={{
                display: 'flex',
                flexDirection: 'column',
                gap: 6,
                overflowY: 'auto',
                maxHeight: 320,
              }}
            >
              {pickerModal === 'games'
                ? INSTALLED_GAMES.map((g) => {
                    const checked = draftGames.includes(g.pkg);
                    return (
                      <button
                        key={g.pkg}
                        type="button"
                        onClick={() =>
                          setDraftGames((prev) =>
                            checked ? prev.filter((x) => x !== g.pkg) : [...prev, g.pkg]
                          )
                        }
                        style={{
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'space-between',
                          padding: '10px 12px',
                          borderRadius: 14,
                          border: 0,
                          background: checked ? PALETTE.PILL_ALT : PALETTE.CARD,
                          color: PALETTE.TEXT,
                          cursor: 'pointer',
                          textAlign: 'left',
                          boxShadow: PALETTE.SHADOW,
                        }}
                      >
                        <div>
                          <div style={{ fontSize: 13, fontWeight: 700 }}>{g.name}</div>
                          <div style={{ fontSize: 11, color: PALETTE.SUB }}>{g.category}</div>
                        </div>
                        <span
                          style={{
                            width: 22,
                            height: 22,
                            borderRadius: 7,
                            background: checked ? cfg.acc : PALETTE.CHIP,
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'center',
                            fontSize: 13,
                            fontWeight: 800,
                          }}
                        >
                          {checked ? '✓' : ''}
                        </span>
                      </button>
                    );
                  })
                : APP_POOL.map((a) => {
                    const checked = draftApps.includes(a.id);
                    return (
                      <button
                        key={a.id}
                        type="button"
                        onClick={() =>
                          setDraftApps((prev) =>
                            checked ? prev.filter((x) => x !== a.id) : [...prev, a.id]
                          )
                        }
                        style={{
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'space-between',
                          padding: '10px 12px',
                          borderRadius: 14,
                          border: 0,
                          background: checked ? PALETTE.PILL_ALT : PALETTE.CARD,
                          color: PALETTE.TEXT,
                          cursor: 'pointer',
                          textAlign: 'left',
                          boxShadow: PALETTE.SHADOW,
                        }}
                      >
                        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                          <span
                            style={{
                              width: 30,
                              height: 30,
                              borderRadius: 10,
                              background: checked ? cfg.acc : PALETTE.CHIP,
                              display: 'flex',
                              alignItems: 'center',
                              justifyContent: 'center',
                              fontSize: 12,
                              fontWeight: 700,
                            }}
                          >
                            {a.abbr}
                          </span>
                          <span style={{ fontSize: 13, fontWeight: 700 }}>{a.name}</span>
                        </div>
                        <span
                          style={{
                            width: 22,
                            height: 22,
                            borderRadius: 7,
                            background: checked ? cfg.acc : PALETTE.CHIP,
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'center',
                            fontSize: 13,
                            fontWeight: 800,
                          }}
                        >
                          {checked ? '✓' : ''}
                        </span>
                      </button>
                    );
                  })}
            </div>
            <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
              <button
                type="button"
                onClick={() => setPickerModal(null)}
                style={{
                  padding: '8px 16px',
                  borderRadius: 12,
                  border: 0,
                  background: PALETTE.CHIP,
                  color: PALETTE.SUB,
                  fontSize: 13,
                  fontWeight: 700,
                  cursor: 'pointer',
                }}
              >
                Batal
              </button>
              <button
                type="button"
                onClick={() => {
                  if (pickerModal === 'games') onSaveGames(draftGames);
                  else onSaveFloatApps(draftApps);
                  setPickerModal(null);
                }}
                style={{
                  padding: '8px 16px',
                  borderRadius: 12,
                  border: 0,
                  background: cfg.acc,
                  color: PALETTE.TEXT,
                  fontSize: 13,
                  fontWeight: 700,
                  cursor: 'pointer',
                }}
              >
                Simpan
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
