import { useEffect, useState } from 'react';
import useTranslation from '../../i18n/useTranslation';
import {
  ESTIMATED_COLD_START_SECONDS,
  getWarmupStartedAt,
  isBackendReady,
  pingBackendOnce,
  subscribeBackendReady,
} from '../../utils/backendWarmup';
import './IntroLoader.css';

type Phase = 'loading' | 'exiting' | 'done';

const MIN_DISPLAY_MS = 1350;
const SKIP_REVEAL_MS = 2200;
const RETRY_INTERVAL_MS = 3500;
const MAX_WARMUP_MS = 75000;

function formatClock(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export default function IntroLoader() {
  const { t } = useTranslation();
  const [phase, setPhase] = useState<Phase>('loading');
  const [elapsedMs, setElapsedMs] = useState(0);
  const [progress, setProgress] = useState(14);
  const [backendUp, setBackendUp] = useState(() => isBackendReady());
  const [showSkip, setShowSkip] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    const mountedAt = Date.now();
    const status = {
      minReady: false,
      fontsDone: false,
      serverDone: isBackendReady(),
      exitStarted: false,
    };

    const triggerExit = () => {
      if (signal.aborted || status.exitStarted) return;
      status.exitStarted = true;
      setProgress(100);
      window.setTimeout(() => {
        if (!signal.aborted) setPhase('exiting');
      }, 180);
      window.setTimeout(() => {
        if (!signal.aborted) setPhase('done');
      }, 680);
    };

    const maybeFinish = () => {
      if (status.minReady && status.fontsDone && status.serverDone) {
        triggerExit();
      }
    };

    const unsub = subscribeBackendReady(() => {
      status.serverDone = true;
      setBackendUp(true);
      maybeFinish();
    });

    const minTimer = window.setTimeout(() => {
      status.minReady = true;
      maybeFinish();
    }, MIN_DISPLAY_MS);

    const skipTimer = window.setTimeout(() => {
      if (!signal.aborted) setShowSkip(true);
    }, SKIP_REVEAL_MS);

    const forceFinishTimer = window.setTimeout(() => {
      triggerExit();
    }, MAX_WARMUP_MS);

    if (typeof document !== 'undefined' && document.fonts?.ready) {
      Promise.race([
        document.fonts.ready,
        new Promise<void>((resolve) => window.setTimeout(resolve, 1200)),
      ]).then(() => {
        status.fontsDone = true;
        maybeFinish();
      });
    } else {
      status.fontsDone = true;
    }

    const attemptPing = async () => {
      if (signal.aborted || status.serverDone) return;
      const ok = await pingBackendOnce(signal);
      if (signal.aborted) return;
      if (ok) {
        status.serverDone = true;
        setBackendUp(true);
        maybeFinish();
      } else {
        window.setTimeout(() => {
          void attemptPing();
        }, RETRY_INTERVAL_MS);
      }
    };

    void attemptPing();

    const ticker = window.setInterval(() => {
      if (signal.aborted || status.exitStarted) return;
      const nowElapsed = Date.now() - getWarmupStartedAt();
      const localElapsed = Date.now() - mountedAt;
      setElapsedMs(nowElapsed);
      if (status.serverDone) {
        setProgress((prev) => Math.max(prev, Math.min(96, Math.round((localElapsed / MIN_DISPLAY_MS) * 96))));
      } else {
        const warmupRatio = Math.min(0.9, nowElapsed / (ESTIMATED_COLD_START_SECONDS * 1000));
        setProgress((prev) => Math.max(prev, Math.round(14 + warmupRatio * 78)));
      }
    }, 250);

    return () => {
      controller.abort();
      unsub();
      window.clearTimeout(minTimer);
      window.clearTimeout(skipTimer);
      window.clearTimeout(forceFinishTimer);
      window.clearInterval(ticker);
    };
  }, []);

  if (phase === 'done') return null;

  const elapsedSec = Math.floor(elapsedMs / 1000);
  const remainingSec = Math.max(0, ESTIMATED_COLD_START_SECONDS - elapsedSec);
  const showWakeupTimer = !backendUp && elapsedMs >= 2200;

  let statusText = t('intro.preparing', 'Preparing seasonal menu & artisan visuals…');
  if (backendUp) {
    statusText = t('intro.ready', 'Patisserie kitchen ready - welcome!');
  } else if (elapsedSec >= 3) {
    statusText = t(
      'intro.wakingServer',
      'Waking cloud kitchen & PostgreSQL database…',
    );
  }

  return (
    <div
      className={`cc-intro-overlay${phase === 'exiting' ? ' exiting' : ''}`}
      role="status"
      aria-live="polite"
      aria-label={t('intro.loadingAria', 'Loading Cherry Cake')}
    >
      <div className="cc-intro-petals" aria-hidden="true">
        <span className="cc-intro-petal p1" />
        <span className="cc-intro-petal p2" />
        <span className="cc-intro-petal p3" />
        <span className="cc-intro-petal p4" />
        <span className="cc-intro-petal p5" />
        <span className="cc-intro-petal p6" />
      </div>

      <div className="cc-intro-card">
        <div className="cc-intro-emblem" aria-hidden="true">
          <div className="cc-intro-halo" />
          <div className="cc-intro-ring outer" />
          <div className="cc-intro-ring inner" />
          <img
            src="/TransparentSakuraFlower.png?v=3"
            alt=""
            className="cc-intro-logo"
            onError={(e) => {
              e.currentTarget.style.display = 'none';
            }}
          />
        </div>

        <p className="cc-intro-eyebrow">
          {t('footer.brandSubtitle', 'Haute Pâtisserie & Café')}
        </p>
        <h1 className="cc-intro-title">Cherry Cake</h1>
        <p className="cc-intro-subtitle">
          {t(
            'intro.tagline',
            'Artisanal cakes crafted across 16 Eurasian regions with warm sakura elegance.',
          )}
        </p>

        <div className="cc-intro-progress-wrap">
          <div className="cc-intro-progress-track">
            <div className="cc-intro-progress-fill" style={{ width: `${progress}%` }} />
          </div>
          <div className="cc-intro-meta-row">
            <span className="cc-intro-status">{statusText}</span>
            {showWakeupTimer && (
              <span className="cc-intro-timer-pill">
                <span className="cc-intro-timer-dot" aria-hidden="true" />
                {remainingSec > 0
                  ? t('intro.dbWarmup', '~{time} DB warm-up', { time: formatClock(remainingSec) })
                  : t('intro.elapsed', '{time} elapsed', { time: formatClock(elapsedSec) })}
              </span>
            )}
          </div>
        </div>

        {showSkip && phase === 'loading' && (
          <button
            type="button"
            className="cc-intro-skip-btn"
            onClick={() => {
              setProgress(100);
              setPhase('exiting');
              window.setTimeout(() => setPhase('done'), 480);
            }}
          >
            {t('intro.enterNow', 'Enter Storefront →')}
          </button>
        )}
      </div>
    </div>
  );
}
