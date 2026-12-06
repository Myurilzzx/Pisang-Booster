import React, { useEffect, useRef, useState } from 'react';
import { evaluateCalc, formatCalcResult } from '../calcEval';
import { PALETTE } from '../constants';
import type { Track } from '../types';

interface FloatingWindowProps {
  appId: string;
  title: string;
  accent: string;
  alpha: number;
  radius: number;
  initialX: number;
  initialY: number;
  zIndex: number;
  notes: string;
  onChangeNotes: (v: string) => void;
  onClose: () => void;
  onFocus: () => void;
  boundsWidth: number;
  boundsHeight: number;
  track?: Track;
  musicPlaying?: boolean;
  musicPos?: number;
  onMusicToggle?: () => void;
  onMusicPrev?: () => void;
  onMusicNext?: () => void;
}

function formatSec(sec: number): string {
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${m}:${String(s).padStart(2, '0')}`;
}

export function FloatingWindow({
  appId,
  title,
  accent,
  alpha,
  radius,
  initialX,
  initialY,
  zIndex,
  notes,
  onChangeNotes,
  onClose,
  onFocus,
  boundsWidth,
  boundsHeight,
  track,
  musicPlaying,
  musicPos = 0,
  onMusicToggle,
  onMusicPrev,
  onMusicNext,
}: FloatingWindowProps) {
  const isCalc = appId === 'mini:calc';
  const isNotes = appId === 'mini:notes';
  const winWidth = Math.min(isCalc ? 220 : 252, Math.max(176, boundsWidth - 16));
  const winHeight = Math.min(isCalc ? 290 : 210, Math.max(168, boundsHeight - 16));

  const clampPos = (x: number, y: number) => ({
    x: Math.max(8, Math.min(Math.max(8, boundsWidth - winWidth - 8), x)),
    y: Math.max(8, Math.min(Math.max(8, boundsHeight - winHeight - 8), y)),
  });

  const [pos, setPos] = useState(() => clampPos(initialX, initialY));
  const [isClosing, setIsClosing] = useState(false);
  const dragRef = useRef<{ startX: number; startY: number; origX: number; origY: number } | null>(
    null
  );

  const handleClose = () => {
    if (isClosing) return;
    setIsClosing(true);
    window.setTimeout(onClose, 130);
  };

  useEffect(() => {
    setPos((prev) => clampPos(prev.x, prev.y));
  }, [boundsWidth, boundsHeight]);

  // Calculator state
  const [expr, setExpr] = useState('');
  // Browser state
  const [browserQuery, setBrowserQuery] = useState('Build item meta terbaru');
  // SMS state
  const [smsDraft, setSmsDraft] = useState('');
  const [smsLog, setSmsLog] = useState<string[]>([
    'Raka: Gas mabar rank?',
    'Kamu: Bentar, lagi loading',
  ]);
  // Recorder state
  const [recActive, setRecActive] = useState(false);
  const [recSeconds, setRecSeconds] = useState(0);
  const [lastSavedRec, setLastSavedRec] = useState<number | null>(null);

  useEffect(() => {
    if (!recActive) return;
    const id = window.setInterval(() => {
      setRecSeconds((s) => s + 1);
    }, 1000);
    return () => window.clearInterval(id);
  }, [recActive]);

  const onPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    onFocus();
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
    setPos(clampPos(dragRef.current.origX + dx, dragRef.current.origY + dy));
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
      if (expr.trim() === '') return;
      const res = evaluateCalc(expr);
      setExpr(res !== null ? formatCalcResult(res) : 'Error');
      return;
    }
    const mapped = k === '÷' ? '/' : k === '×' ? '*' : k === '−' ? '-' : k;
    setExpr((prev) => (prev === 'Error' ? mapped : prev + mapped));
  };

  const bgAlpha = Math.max(0.84, alpha / 100);
  const browserPresets = ['Build Meta', 'Tier List', 'Combo Skill'];

  return (
    <div
      onPointerDown={onFocus}
      className={isClosing ? undefined : 'bb-pop-in'}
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
        zIndex,
        backdropFilter: 'blur(6px)',
        opacity: isClosing ? 0 : 1,
        transform: isClosing ? 'scale(0.92)' : undefined,
        transition: isClosing ? 'opacity 130ms ease, transform 130ms ease' : undefined,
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
        <span style={{ fontSize: 12, fontWeight: 700, color: PALETTE.TEXT }}>{title}</span>
        <button
          type="button"
          onClick={handleClose}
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
            placeholder="Tulis catatan di sini…"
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
              className="bb-num"
              style={{
                background: PALETTE.CARD,
                borderRadius: 12,
                padding: '6px 10px',
                textAlign: 'right',
                fontSize: 19,
                fontWeight: 700,
                minHeight: 36,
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
                          fontWeight: 700,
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
          <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 6, minHeight: 0 }}>
            <input
              type="text"
              value={browserQuery}
              onChange={(e) => setBrowserQuery(e.target.value)}
              placeholder="Cari panduan atau build…"
              style={{
                border: 0,
                borderRadius: 12,
                padding: '6px 10px',
                fontSize: 12,
                background: PALETTE.CARD,
                color: PALETTE.TEXT,
                outline: 'none',
              }}
            />
            <div style={{ display: 'flex', gap: 4 }}>
              {browserPresets.map((preset) => (
                <button
                  key={preset}
                  type="button"
                  onClick={() => setBrowserQuery(preset)}
                  style={{
                    flex: 1,
                    border: 0,
                    borderRadius: 8,
                    padding: '4px 6px',
                    background: browserQuery === preset ? accent : PALETTE.CHIP,
                    color: PALETTE.TEXT,
                    fontSize: 10,
                    fontWeight: 700,
                    cursor: 'pointer',
                  }}
                >
                  {preset}
                </button>
              ))}
            </div>
            <div
              className="bb-scroll-hidden"
              style={{
                flex: 1,
                borderRadius: 12,
                background: PALETTE.CARD,
                padding: 8,
                fontSize: 11,
                color: PALETTE.SUB,
                lineHeight: 1.45,
                overflowY: 'auto',
              }}
            >
              <div style={{ fontWeight: 700, color: PALETTE.TEXT, marginBottom: 3 }}>
                Hasil: {browserQuery || 'Beranda'}
              </div>
              Ringkasan cepat "{browserQuery || 'tips push rank'}" kebuka mengambang tanpa perlu
              keluar dari game.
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
                  fontWeight: 700,
                  cursor: 'pointer',
                }}
              >
                Kirim
              </button>
            </form>
          </div>
        )}

        {appId === 'sys:recorder' && (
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
              gap: 8,
              textAlign: 'center',
            }}
          >
            <div style={{ fontSize: 13, fontWeight: 700 }}>
              {recActive ? 'Lagi merekam…' : 'Perekam Suara'}
            </div>
            <div
              className="bb-num"
              style={{
                fontSize: 22,
                fontWeight: 800,
                color: recActive ? PALETTE.RED : PALETTE.TEXT,
              }}
            >
              {formatSec(recSeconds)}
            </div>
            <button
              type="button"
              onClick={() => {
                if (recActive) {
                  setRecActive(false);
                  setLastSavedRec(recSeconds);
                } else {
                  setRecSeconds(0);
                  setLastSavedRec(null);
                  setRecActive(true);
                }
              }}
              style={{
                border: 0,
                borderRadius: 999,
                padding: '8px 18px',
                background: recActive ? PALETTE.RED : accent,
                color: recActive ? '#FFFFFF' : PALETTE.TEXT,
                fontSize: 12,
                fontWeight: 700,
                cursor: 'pointer',
              }}
            >
              {recActive ? 'Stop Rekam' : 'Mulai Rekam'}
            </button>
            {lastSavedRec !== null && !recActive && (
              <div className="bb-num" style={{ fontSize: 10, color: PALETTE.GREEN, fontWeight: 700 }}>
                Rekaman tersimpan ({formatSec(lastSavedRec)})
              </div>
            )}
          </div>
        )}

        {appId === 'sys:music' && (
          <div
            style={{
              flex: 1,
              borderRadius: 14,
              background: PALETTE.CARD,
              padding: 10,
              display: 'flex',
              flexDirection: 'column',
              justifyContent: 'space-between',
              gap: 6,
            }}
          >
            <div>
              <div
                style={{
                  fontSize: 13,
                  fontWeight: 800,
                  whiteSpace: 'nowrap',
                  overflow: 'hidden',
                  textOverflow: 'ellipsis',
                }}
              >
                {track?.title ?? 'Pemutar Musik'}
              </div>
              <div style={{ fontSize: 11, color: PALETTE.SUB }}>
                {track?.artist ?? 'Playlist Game'}
              </div>
            </div>

            {track && (
              <div>
                <div
                  style={{
                    height: 4,
                    borderRadius: 2,
                    background: PALETTE.TRACK_OFF,
                    overflow: 'hidden',
                  }}
                >
                  <div
                    style={{
                      height: '100%',
                      width: `${Math.min(100, (musicPos / track.dur) * 100).toFixed(1)}%`,
                      background: accent,
                    }}
                  />
                </div>
                <div
                  className="bb-num"
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    fontSize: 10,
                    color: PALETTE.SUB,
                    marginTop: 3,
                  }}
                >
                  <span>{formatSec(musicPos)}</span>
                  <span>{formatSec(track.dur)}</span>
                </div>
              </div>
            )}

            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 12 }}>
              <button
                type="button"
                onClick={onMusicPrev}
                aria-label="Lagu sebelumnya"
                style={{
                  width: 30,
                  height: 30,
                  border: 0,
                  borderRadius: 15,
                  background: PALETTE.CHIP,
                  color: PALETTE.TEXT,
                  cursor: 'pointer',
                  fontSize: 12,
                  fontWeight: 800,
                }}
              >
                ⏮
              </button>
              <button
                type="button"
                onClick={onMusicToggle}
                aria-label="Putar atau jeda"
                style={{
                  width: 38,
                  height: 38,
                  border: 0,
                  borderRadius: 19,
                  background: accent,
                  color: PALETTE.TEXT,
                  cursor: 'pointer',
                  fontSize: 13,
                  fontWeight: 800,
                }}
              >
                {musicPlaying ? '❚❚' : '▶'}
              </button>
              <button
                type="button"
                onClick={onMusicNext}
                aria-label="Lagu berikutnya"
                style={{
                  width: 30,
                  height: 30,
                  border: 0,
                  borderRadius: 15,
                  background: PALETTE.CHIP,
                  color: PALETTE.TEXT,
                  cursor: 'pointer',
                  fontSize: 12,
                  fontWeight: 800,
                }}
              >
                ⏭
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
