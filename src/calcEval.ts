/** Evaluator ekspresi sederhana: + − × ÷, kurung, desimal, minus unary. Ported from MiniApps.kt. */
export function evaluateCalc(input: string): number | null {
  if (!input.trim()) return null;
  let i = 0;

  function expr(): number {
    let v = term();
    while (i < input.length && (input[i] === '+' || input[i] === '-')) {
      const op = input[i++];
      const r = term();
      v = op === '+' ? v + r : v - r;
    }
    return v;
  }

  function term(): number {
    let v = factor();
    while (i < input.length && (input[i] === '*' || input[i] === '/')) {
      const op = input[i++];
      const r = factor();
      v = op === '*' ? v * r : v / r;
    }
    return v;
  }

  function factor(): number {
    if (i < input.length && input[i] === '-') {
      i++;
      return -factor();
    }
    if (i < input.length && input[i] === '(') {
      i++;
      const v = expr();
      if (i < input.length && input[i] === ')') {
        i++;
      } else {
        throw new Error('kurung');
      }
      return v;
    }
    const start = i;
    while (i < input.length && ((input[i] >= '0' && input[i] <= '9') || input[i] === '.')) {
      i++;
    }
    if (start === i) throw new Error('angka');
    const num = Number(input.slice(start, i));
    if (Number.isNaN(num)) throw new Error('nan');
    return num;
  }

  try {
    const v = expr();
    if (i >= input.length && Number.isFinite(v)) {
      return v;
    }
    return null;
  } catch {
    return null;
  }
}

export function formatCalcResult(v: number): string {
  if (v === Math.floor(v) && Math.abs(v) < 1e15) {
    return Math.trunc(v).toString();
  }
  return Number(v.toFixed(8)).toString();
}
