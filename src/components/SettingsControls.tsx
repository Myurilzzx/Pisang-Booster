import React from 'react';
import { PALETTE, SWATCHES } from '../constants';
import type { SidebarConfig } from '../types';

interface SettingsControlsProps {
  cfg: SidebarConfig;
  onPatch: (patch: Partial<SidebarConfig>) => void;
  onReset: () => void;
  compact?: boolean;
  includeAlwaysShow?: boolean;
}

export function SettingsControls({
  cfg,
  onPatch,
  onReset,
  compact = false,
  includeAlwaysShow = false,
}: SettingsControlsProps) {
  const acc = cfg.acc;
  const rowHeight = compact ? 40 : 48;
  const fontSize = compact ? 12 : 14;
  const btnHeight = compact ? 28 : 32;
  const btnMinW = compact ? 40 : 48;
  const btnFontSize = compact ? 11 : 13;
  const swatchSize = compact ? 22 : 26;
  const stepBtnSize = compact ? 28 : 32;
  const stepFontSize = compact ? 16 : 18;

  const rowStyle: React.CSSProperties = {
    flex: 'none',
    minHeight: rowHeight,
    borderRadius: 18,
    background: PALETTE.CARD,
    padding: '0 12px',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
    fontSize,
    fontWeight: 600,
    color: PALETTE.TEXT,
    boxShadow: PALETTE.SHADOW,
  };

  const optBtn = (on: boolean, label: string, onClick: () => void, key: string) => (
    <button
      key={key}
      type="button"
      onClick={onClick}
      aria-pressed={on}
      style={{
        minWidth: btnMinW,
        height: btnHeight,
        padding: compact ? '0 8px' : '0 12px',
        border: 0,
        borderRadius: 12,
        background: on ? acc : PALETTE.CHIP,
        color: on ? PALETTE.TEXT : PALETTE.SUB,
        fontSize: btnFontSize,
        fontWeight: 600,
        cursor: 'pointer',
      }}
    >
      {label}
    </button>
  );

  const stepper = (
    label: string,
    text: string,
    onDec: () => void,
    onInc: () => void
  ) => (
    <div style={rowStyle}>
      <span>{label}</span>
      <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
        <button
          type="button"
          onClick={onDec}
          aria-label={`Kurangi ${label}`}
          style={{
            width: stepBtnSize,
            height: stepBtnSize,
            border: 0,
            borderRadius: 12,
            background: PALETTE.TRACK_OFF,
            color: PALETTE.TEXT,
            fontSize: stepFontSize,
            fontWeight: 600,
            cursor: 'pointer',
            padding: 0,
          }}
        >
          −
        </button>
        <span style={{ minWidth: 44, textAlign: 'center', fontSize, fontWeight: 600 }}>
          {text}
        </span>
        <button
          type="button"
          onClick={onInc}
          aria-label={`Tambah ${label}`}
          style={{
            width: stepBtnSize,
            height: stepBtnSize,
            border: 0,
            borderRadius: 12,
            background: PALETTE.TRACK_OFF,
            color: PALETTE.TEXT,
            fontSize: stepFontSize,
            fontWeight: 600,
            cursor: 'pointer',
            padding: 0,
          }}
        >
          +
        </button>
      </div>
    </div>
  );

  const switchRow = (label: string, checked: boolean, onToggle: () => void) => (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      onClick={onToggle}
      style={{
        ...rowStyle,
        width: '100%',
        border: 0,
        textAlign: 'left',
        cursor: 'pointer',
      }}
    >
      <span>{label}</span>
      <span
        style={{
          flex: 'none',
          width: 40,
          height: 24,
          borderRadius: 18,
          background: checked ? acc : PALETTE.BORDER,
          padding: 3,
          display: 'flex',
          justifyContent: checked ? 'flex-end' : 'flex-start',
          transition: 'background 0.15s',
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

  const tabItems: Array<{ key: keyof SidebarConfig['tabs']; label: string }> = [
    { key: 'booster', label: 'BOOST' },
    { key: 'music', label: 'MUSIK' },
    { key: 'adv', label: 'ADV' },
    { key: 'apps', label: 'APP' },
  ];

  return (
    <>
      <div style={rowStyle}>
        <span>Posisi</span>
        <div style={{ display: 'flex', gap: 4 }}>
          {optBtn(cfg.side === 'kiri', 'KIRI', () => onPatch({ side: 'kiri' }), 'kiri')}
          {optBtn(cfg.side === 'kanan', 'KANAN', () => onPatch({ side: 'kanan' }), 'kanan')}
        </div>
      </div>

      <div style={rowStyle}>
        <span>Tinggi</span>
        <div style={{ display: 'flex', gap: 4 }}>
          {(['ATAS', 'TENGAH', 'BAWAH'] as const).map((l, i) =>
            optBtn(cfg.y === i, l, () => onPatch({ y: i as 0 | 1 | 2 }), l)
          )}
        </div>
      </div>

      {stepper(
        'Transparansi',
        `${cfg.alpha}%`,
        () => onPatch({ alpha: Math.max(30, cfg.alpha - 10) }),
        () => onPatch({ alpha: Math.min(100, cfg.alpha + 10) })
      )}

      {stepper(
        'Ukuran',
        `${cfg.size}%`,
        () => onPatch({ size: Math.max(70, cfg.size - 10) }),
        () => onPatch({ size: Math.min(100, cfg.size + 10) })
      )}

      {stepper(
        'Sudut',
        `${cfg.radius}px`,
        () => onPatch({ radius: Math.max(0, cfg.radius - 4) }),
        () => onPatch({ radius: Math.min(28, cfg.radius + 4) })
      )}

      {stepper(
        'Batas suhu',
        `${cfg.thermalLimit}°C`,
        () => onPatch({ thermalLimit: Math.max(55, cfg.thermalLimit - 5) }),
        () => onPatch({ thermalLimit: Math.min(95, cfg.thermalLimit + 5) })
      )}

      <div style={rowStyle}>
        <span>Warna aksen</span>
        <div style={{ display: 'flex', gap: compact ? 6 : 8 }}>
          {SWATCHES.map((sw) => (
            <button
              key={sw.name}
              type="button"
              onClick={() => onPatch({ acc: sw.color })}
              aria-label={sw.name}
              title={sw.name}
              style={{
                width: swatchSize,
                height: swatchSize,
                borderRadius: '50%',
                border: 0,
                padding: 0,
                background: sw.color,
                boxShadow:
                  cfg.acc === sw.color
                    ? '0 0 0 2px #FBF6E8, 0 0 0 4px #3A2B16'
                    : 'none',
                cursor: 'pointer',
              }}
            />
          ))}
        </div>
      </div>

      <div style={rowStyle}>
        <span>Tab</span>
        <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
          {tabItems.map(({ key, label }) =>
            optBtn(
              cfg.tabs[key],
              label,
              () => onPatch({ tabs: { ...cfg.tabs, [key]: !cfg.tabs[key] } }),
              key
            )
          )}
        </div>
      </div>

      {switchRow('Ciutkan otomatis', cfg.auto, () => onPatch({ auto: !cfg.auto }))}

      {includeAlwaysShow &&
        switchRow('Selalu tampil', cfg.alwaysShow, () =>
          onPatch({ alwaysShow: !cfg.alwaysShow })
        )}

      <button
        type="button"
        onClick={onReset}
        style={{
          flex: 'none',
          width: '100%',
          minHeight: rowHeight,
          border: 0,
          borderRadius: 18,
          background: 'transparent',
          boxShadow: `inset 0 0 0 1.5px ${PALETTE.BORDER}`,
          color: PALETTE.ORANGE,
          fontSize,
          fontWeight: 600,
          letterSpacing: '0.04em',
          cursor: 'pointer',
        }}
      >
        ATUR ULANG
      </button>
    </>
  );
}
