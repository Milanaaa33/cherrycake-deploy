import { describe, expect, it } from 'vitest';
import { LANGUAGES } from './languages';
import { UI_TRANSLATIONS } from './translations';

const NEW_I18N_KEYS = [
  'intro.loadingAria',
  'intro.preparing',
  'intro.ready',
  'intro.wakingServer',
  'intro.tagline',
  'intro.dbWarmup',
  'intro.elapsed',
  'intro.enterNow',
  'menu.dbWakingTitle',
  'menu.dbEstimatedRemaining',
  'menu.dbFinalizing',
  'menu.dbRetryingIn',
  'menu.dbConnecting',
  'menu.dbCheckNow',
  'common.tryAgain',
  'common.loading',
  'toast.close',
  'toast.serverUnreachable',
  'menu.loadingOptions',
  'cart.calculating',
  'checkout.loadingOptions',
  'checkout.loadingSlots',
] as const;

function placeholders(text: string): string[] {
  return [...text.matchAll(/\{(\w+)\}/g)].map((m) => m[1]).sort();
}

describe('16-language coverage for notifications, intro, loading, and menu wake-up', () => {
  it('provides non-empty translations and matching placeholders for all 16 languages', () => {
    expect(LANGUAGES).toHaveLength(16);
    const enDict = UI_TRANSLATIONS.en;

    for (const lang of LANGUAGES) {
      const dict = UI_TRANSLATIONS[lang.code];
      expect(dict, `Missing dictionary for ${lang.code}`).toBeDefined();

      for (const key of NEW_I18N_KEYS) {
        const value = dict[key];
        expect(value, `Missing ${key} for ${lang.code}`).toBeTruthy();
        expect(placeholders(value), `Placeholder mismatch for ${lang.code}.${key}`).toEqual(
          placeholders(enDict[key]),
        );
      }
    }
  });
});
