import express from 'express';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT) || 3000;
const IS_PRODUCTION = process.env.NODE_ENV === 'production';

const LOTTO_BASE_URL = 'https://services.lotto-hessen.de/spielinformationen/gewinnzahlen';

interface LottoHessenDto {
  Datum?: string | null;
  Ziehung?: string | null;
  Superzahl?: number | null;
  Zahl?: number[] | null;
  Eurozahl?: number[] | null;
  Spiel77?: string | null;
  Super6?: string | null;
}

interface LottoAddonDto {
  Datum?: string | null;
  Ziehung?: string | null;
  Zahl?: unknown;
  Gewinnzahl?: unknown;
  Nummer?: unknown;
}

async function fetchJsonWithTimeout<T>(url: string, timeoutMs = 8000): Promise<T> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, {
      signal: controller.signal,
      headers: {
        Accept: 'application/json',
        'User-Agent': 'SeitenWelt-Web/1.0'
      }
    });
    if (!res.ok) {
      throw new Error(`HTTP ${res.status}`);
    }
    return (await res.json()) as T;
  } finally {
    clearTimeout(timer);
  }
}

function extractAddonDigits(dto: LottoAddonDto | null, expectedLength: number): string {
  if (!dto) return '';
  const candidates = [dto.Zahl, dto.Gewinnzahl, dto.Nummer];
  for (const raw of candidates) {
    let digits = '';
    if (typeof raw === 'string') {
      digits = raw.replace(/\D/g, '');
    } else if (typeof raw === 'number' && Number.isFinite(raw)) {
      digits = Math.trunc(raw).toString().padStart(expectedLength, '0');
    } else if (Array.isArray(raw)) {
      digits = raw.map((item) => String(item ?? '').replace(/\D/g, '')).join('');
    }
    if (digits.length >= expectedLength) {
      return digits.slice(-expectedLength);
    }
  }
  return '';
}

async function startServer() {
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '2mb' }));

  app.get('/api/health', (_req, res) => {
    res.json({ ok: true, service: 'seitenwelt-web', port: PORT });
  });

  app.get('/api/lotto/draw/:gameType', async (req, res) => {
    const rawType = String(req.params.gameType || '').toUpperCase();
    const isEuro = rawType === 'EUROJACKPOT';
    try {
      if (isEuro) {
        const dto = await fetchJsonWithTimeout<LottoHessenDto>(`${LOTTO_BASE_URL}/eurojackpot`);
        res.json({
          gameType: 'EUROJACKPOT',
          datum: dto.Datum ?? '',
          ziehung: dto.Ziehung ?? '',
          superzahl: null,
          zahl: Array.isArray(dto.Zahl) ? dto.Zahl : [],
          eurozahl: Array.isArray(dto.Eurozahl) ? dto.Eurozahl : [],
          spiel77: '',
          super6: ''
        });
        return;
      }

      const [mainRes, s77Res, s6Res] = await Promise.allSettled([
        fetchJsonWithTimeout<LottoHessenDto>(`${LOTTO_BASE_URL}/lotto`),
        fetchJsonWithTimeout<LottoAddonDto>(`${LOTTO_BASE_URL}/spiel77`),
        fetchJsonWithTimeout<LottoAddonDto>(`${LOTTO_BASE_URL}/super6`)
      ]);

      if (mainRes.status !== 'fulfilled') {
        const reason = mainRes.reason instanceof Error ? mainRes.reason.message : 'Unbekannter Fehler';
        res.status(502).json({ error: `Ziehungsdaten konnten nicht geladen werden (${reason}).` });
        return;
      }

      const dto = mainRes.value;
      const inlineS77 = String(dto.Spiel77 ?? '').replace(/\D/g, '').slice(-7);
      const inlineS6 = String(dto.Super6 ?? '').replace(/\D/g, '').slice(-6);
      const s77Fallback =
        s77Res.status === 'fulfilled' ? extractAddonDigits(s77Res.value, 7) : '';
      const s6Fallback =
        s6Res.status === 'fulfilled' ? extractAddonDigits(s6Res.value, 6) : '';

      res.json({
        gameType: 'LOTTO_6AUS49',
        datum: dto.Datum ?? '',
        ziehung: dto.Ziehung ?? '',
        superzahl: typeof dto.Superzahl === 'number' ? dto.Superzahl : null,
        zahl: Array.isArray(dto.Zahl) ? dto.Zahl : [],
        eurozahl: [],
        spiel77: inlineS77.length === 7 ? inlineS77 : s77Fallback,
        super6: inlineS6.length === 6 ? inlineS6 : s6Fallback
      });
    } catch (error) {
      const msg = error instanceof Error ? error.message : 'Abruf fehlgeschlagen';
      res.status(502).json({ error: `Ziehungsdaten konnten nicht geladen werden (${msg}).` });
    }
  });

  if (IS_PRODUCTION) {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('{*splat}', (_req, res) => {
      res.sendFile(path.join(distDir, 'index.html'));
    });
  } else {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: {
        middlewareMode: true,
        hmr: false
      },
      appType: 'spa'
    });
    app.use(vite.middlewares);
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`SeitenWelt Web server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
