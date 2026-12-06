import React, { useRef, useState } from 'react';
import { evaluateCalc, formatCalcResult } from '../calcEval';
import { PALETTE } from '../constants';

interface FloatingWindowProps {
  appId: string;
  title: string;
  accent: string;
  alpha: number;
  radius: number;
  initialX: number;
  initialY: number;
  notes: string;
  onChangeNotes: (v: string) => void;
  onClose: () => void;
  boundsWidth: number;
  boundsHeight: number;
}

export function FloatingWindow({
  appId,
  title,
  accent,
  alpha,
  radius,
  initialX,
  initialY,
  notes,
  onChangeNotes,
  onClose,
  boundsWidth,
  boundsHeight,
}: FloatingWindowProps) {
  const isCalc = appId === 'mini:calc';
  const isNotes = appId === 'mini:notes';
  const winWidth = isCalc ? 228 : 260;
  const winHeight = isCalc ? 304 : 210;

  const [pos, setPos] = useState({ x: initialX, y: initialY });
  const dragRef = useRef<{ startX: number; startY: number; origX: number; origY: number } | null>(
    null
  );

  // Calculator state
  const [expr, setExpr] = useState('');
  // Simulated mini-app states for system freeform apps
  const [browserQuery, setBrowserQuery] = useState('Guide build item meta');
  const [smsDraft, setSmsDraft] = useState('');
  const [smsLog, setSmsLog] = useState<string[]>(['Raka: Gas mabar rank?', 'Kamu: Bentar, lagi loading']);
  const [recActive, setRecActive] = useState(false);

  const onPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if ((e.target as HTMLElement).closest('button')) return;
    e.currentTarget.setPointerCapture(e.pointerId);
    dragRef.current = {
      startX: e.clientX,
      startY: e.clientY,
      origX: pos.x,
      origY: pos.y,
    };
  };

  const onPointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragRef.current) return;
    const dx = e.clientX - dragRef.current.startX;
    const dy = e.clientY - dragRef.current.startY;
    const nextX = Math.max(8, Math.min(boundsWidth - winWidth - 8, dragRef.current.origX + dx));
    const nextY = Math.max(8, Math.min(boundsHeight - winHeight - 8, dragRef.current.origY + dy));
    setPos({ x: nextX, y: nextY });
  };

  const onPointerUp = () => {
    dragRef.current = null;
  };

  const calcRows = [
    ['C', '⌫', '÷', '×'],
    ['7', '8', '9', '−'],
    ['4', '5', '6', '+'],
    ['1', '2', '3', '='],
    ['0', '.', '(', ')'],
  ];

  const handleCalcKey = (k: string) => {
    if (k === 'C') {
      setExpr('');
      return;
    }
    if (k === '⌫') {
      setExpr((prev) => (prev === 'Error' ? '' : prev.slice(0, -1)));
      return;
    }
    if (k === '=') {
      const res = evaluateCalc(expr);
      setExpr(res !== null ? formatCalcResult(res) : 'Error');
      return;
    }
    const mapped = k === '÷' ? '/' : k === '×' ? '*' : k === '−' ? '-' : k;
    setExpr((prev) => (prev === 'Error' ? mapped : prev + mapped));
  };

  const bgAlpha = Math.max(0.82, alpha / 100);

  return (
    <div
      style={{
        position: 'absolute',
        left: pos.x,
        top: pos.y,
        width: winWidth,
        height: winHeight,
        borderRadius: Math.max(12, radius),
        background: `rgba(251, 246, 232, ${bgAlpha})`,
        color: PALETTE.TEXT,
        boxShadow: '0 12px 28px rgba(0,0,0,0.42)',
        display: 'flex',
        flexDirection: 'column',
        overflow: 'hidden',
        zIndex: 30,
        backdropFilter: 'blur(6px)',
      }}
    >
      {/* Draggable Title Bar */}
      <div
        onPointerDown={onPointerDown}
        onPointerMove={onPointerMove}
        onPointerUp={onPointerUp}
        style={{
          background: accent,
          padding: '6px 10px',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          cursor: 'grab',
          touchAction: 'none',
        }}
      >
        <span style={{ fontSize: 12, fontWeight: 600, color: PALETTE.TEXT }}>{title}</span>
        <button
          type="button"
          onClick={onClose}
          aria-label={`Tutup ${title}`}
          style={{
            border: 0,
            background: 'rgba(58,43,22,0.12)',
            color: PALETTE.TEXT,
            width: 22,
            height: 22,
            borderRadius: 11,
            fontSize: 12,
            fontWeight: 700,
            cursor: 'pointer',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: 0,
          }}
        >
          ✕
        </button>
      </div>

      {/* Content */}
      <div style={{ flex: 1, padding: 8, display: 'flex', flexDirection: 'column', minHeight: 0 }}>
        {isNotes && (
          <textarea
            value={notes}
            onChange={(e) => onChangeNotes(e.target.value)}
            placeholder="Tulis catatan…"
            style={{
              flex: 1,
              width: '100%',
              border: 0,
              borderRadius: 14,
              background: PALETTE.CARD,
              color: PALETTE.TEXT,
              fontFamily: 'inherit',
              fontSize: 13,
              padding: 10,
              resize: 'none',
              outline: 'none',
            }}
          />
        )}

        {isCalc && (
          <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 4 }}>
            <div
              style={{
                background: PALETTE.CARD,
                borderRadius: 12,
                padding: '6px 10px',
                textAlign: 'right',
                fontSize: 20,
                fontWeight: 600,
                minHeight: 38,
                overflow: 'hidden',
                textOverflow: 'ellipsis',
                whiteSpace: 'nowrap',
              }}
            >
              {expr === '' ? '0' : expr.replace(/\*/g, '×').replace(/\//g, '÷')}
            </div>
            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 4 }}>
              {calcRows.map((row, ri) => (
                <div key={ri} style={{ flex: 1, display: 'flex', gap: 4 }}>
                  {row.map((k) => {
                    const strong = ['=', '+', '−', '×', '÷'].includes(k);
                    return (
                      <button
                        key={k}
                        type="button"
                        onClick={() => handleCalcKey(k)}
                        style={{
                          flex: 1,
                          border: 0,
                          borderRadius: 12,
                          background: strong ? accent : PALETTE.CHIP,
                          color: PALETTE.TEXT,
                          fontSize: 15,
                          fontWeight: 600,
                          cursor: 'pointer',
                        }}
                      >
                        {k}
                      </button>
                    );
                  })}
                </div>
              ))}
            </div>
          </div>
        )}

        {appId === 'sys:browser' && (
          <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 6 }}>
            <input
              type="text"
              value={browserQuery}
              onChange={(e) => setBrowserQuery(e.target.value)}
              style={{
                border: 0,
                borderRadius: 12,
                padding: '6px 10px',
                fontSize: 12,
                background: PALETTE.CARD,
                color: PALETTE.TEXT,
                fontFamily: 'inherit',
              }}
            />
            <div
              style={{
                flex: 1,
                borderRadius: 12,
                background: PALETTE.CARD,
                padding: 10,
                fontSize: 11,
                color: PALETTE.SUB,
                lineHeight: 1.5,
              }}
            >
              <div style={{ fontWeight: 600, color: PALETTE.TEXT, marginBottom: 4 }}>
                Jendela Mengambang · Browser
              </div>
              Menampilkan pencarian cepat untuk "{browserQuery}" tanpa keluar dari game.
            </div>
          </div>
        )}

        {appId === 'sys:sms' && (
          <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 6, minHeight: 0 }}>
            <div
              className="bb-scroll-hidden"
              style={{
                flex: 1,
                borderRadius: 12,
                background: PALETTE.CARD,
                padding: 8,
                overflowY: 'auto',
                display: 'flex',
                flexDirection: 'column',
                gap: 4,
                fontSize: 11,
              }}
            >
              {smsLog.map((m, i) => (
                <div
                  key={i}
                  style={{
                    background: PALETTE.CHIP,
                    padding: '4px 8px',
                    borderRadius: 8,
                  }}
                >
                  {m}
                </div>
              ))}
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!smsDraft.trim()) return;
                setSmsLog((prev) => [...prev, `Kamu: ${smsDraft.trim()}`]);
                setSmsDraft('');
              }}
              style={{ display: 'flex', gap: 4 }}
            >
              <input
                type="text"
                value={smsDraft}
                onChange={(e) => setSmsDraft(e.target.value)}
                placeholder="Balas cepat…"
                style={{
                  flex: 1,
                  minWidth: 0,
                  border: 0,
                  borderRadius: 10,
                  padding: '5px 8px',
                  fontSize: 11,
                  background: PALETTE.CARD,
                  color: PALETTE.TEXT,
                  fontFamily: 'inherit',
                }}
              />
              <button
                type="submit"
                style={{
                  border: 0,
                  borderRadius: 10,
                  padding: '5px 10px',
                  background: accent,
                  color: PALETTE.TEXT,
                  fontSize: 11,
                  fontWeight: 600,
                  cursor: 'pointer',
                }}
              >
                Kirim
              </button>
            </form>
          </div>
        )}

        {(appId === 'sys:music' || appId === 'sys:recorder') && (
          <div
            style={{
              flex: 1,
              borderRadius: 14,
              background: PALETTE.CARD,
              padding: 12,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'center',
              gap: 10,
              textAlign: 'center',
            }}
          >
            <div style={{ fontSize: 13, fontWeight: 600 }}>
              {appId === 'sys:recorder'
                ? recActive
                  ? 'Merekam suara…'
                  : 'Perekam Suara Siap'
                : 'Pemutar Musik Mengambang'}
            </div>
            {appId === 'sys:recorder' ? (
              <button
                type="button"
                onClick={() => setRecActive((r) => !r)}
                style={{
                  border: 0,
                  borderRadius: 999,
                  padding: '8px 16px',
                  background: recActive ? PALETTE.RED : accent,
                  color: recActive ? '#FFFFFF' : PALETTE.TEXT,
                  fontSize: 12,
                  fontWeight: 600,
                  cursor: 'pointer',
                }}
              >
                {recActive ? 'Hentikan' : 'Mulai Rekam'}
              </button>
            ) : (
              <div style={{ fontSize: 11, color: PALETTE.SUB }}>
                Gunakan tab MUSIK di sidebar untuk kontrol penuh lagu.
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
