import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createRequire } from 'node:module';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const MARKETING_DIR = path.resolve(__dirname, '..');
const RAW_DIR = path.join(MARKETING_DIR, 'raw-captures');
const OUT_BASE = path.join(MARKETING_DIR, 'play-store-screenshots');

function loadPlaywright() {
  const require = createRequire(import.meta.url);
  try {
    return require('playwright');
  } catch {
    const localFallback = 'C:/Users/Ved Malve/Documents/YTtoMP3Conv/node_modules/playwright/index.mjs';
    if (fs.existsSync(localFallback)) {
      return require(localFallback);
    }
    throw new Error('Playwright not found. Run "npm install" inside marketing/screenshot-generator.');
  }
}

function imgDataUri(filename) {
  const fullPath = path.join(RAW_DIR, filename);
  if (!fs.existsSync(fullPath)) {
    throw new Error(`Missing genuine app capture: ${fullPath}`);
  }
  const b64 = fs.readFileSync(fullPath).toString('base64');
  return `data:image/png;base64,${b64}`;
}

const SLIDE_SPECS = [
  {
    file: '01_home_dashboard.png',
    badge: 'SPACEDREP v1.2 · 100% FREE',
    title: 'Remember more.\nRevise smarter.',
    subtitle: 'Open straight to due & overdue reviews, track streaks, and plan your 7-day study load.',
    theme: 'dark',
    screenKey: '01_home.png',
  },
  {
    file: '02_review_workflow.png',
    badge: 'FSRS-6 MEMORY ENGINE',
    title: 'Rate recall.\nMaster faster.',
    subtitle: '21-parameter FSRS-6 previews your exact next interval for Relearn, Hard, Good, and Easy.',
    theme: 'light',
    screenKey: '02_rating.png',
  },
  {
    file: '03_topics_projects.png',
    badge: 'SUBJECT ORGANIZATION',
    title: 'Organize topics\nby project & stage.',
    subtitle: 'Filter Unseen to Mastered, batch move subjects, or anchor revisions to any past date.',
    theme: 'dark',
    screenKey: '03_topics.png',
  },
  {
    file: '04_analytics_heatmap.png',
    badge: '19 OFFLINE INSIGHTS',
    title: 'Honest analytics\n& 52-week heatmap.',
    subtitle: 'Inspect your Forgetting Curve, Challenging Topics Radar, Time-of-Day accuracy & overdue debt.',
    theme: 'light',
    screenKey: '04_analytics.png',
  },
  {
    file: '05_multilingual_rtl.png',
    badge: '32 LANGUAGES + RTL',
    title: 'Study in your\nnative language.',
    subtitle: 'Supports all 22 Indian Scheduled Languages + 10 International languages with RTL mirroring.',
    theme: 'dark',
    screenKey: '06_languages.png',
  },
  {
    file: '06_widget_help_free.png',
    badge: 'HOME WIDGET + GUIDE',
    title: 'Due counts right\non your home screen.',
    subtitle: 'Resizable Light/Dark launcher widget, searchable User Guide, JSON backups — zero ads forever.',
    theme: 'light',
    screenKey: '05_help_guide.png',
    includeWidget: true,
  },
];

const FORM_FACTORS = [
  {
    name: 'phone',
    width: 1080,
    height: 1920,
    layout: 'vertical',
  },
  {
    name: 'tablet',
    width: 2560,
    height: 1600,
    layout: 'split',
  },
  {
    name: 'foldable',
    width: 1840,
    height: 2208,
    layout: 'vertical',
  },
];

function buildSlideHtml(form, slide) {
  const isDark = slide.theme === 'dark';
  const mainUri = imgDataUri(`${form.name}_${slide.screenKey}`);
  const widgetUri = slide.includeWidget ? imgDataUri('v120_widget_due_reviews.png') : null;

  const bgGradient = isDark
    ? 'radial-gradient(circle at 20% 15%, rgba(79,70,229,0.34), transparent 52%), radial-gradient(circle at 85% 85%, rgba(14,165,233,0.22), transparent 50%), linear-gradient(155deg, #070B14 0%, #0F172A 100%)'
    : 'radial-gradient(circle at 18% 12%, rgba(79,70,229,0.14), transparent 48%), radial-gradient(circle at 85% 85%, rgba(14,165,233,0.14), transparent 46%), linear-gradient(155deg, #F8FAFC 0%, #EEF2FF 100%)';

  const titleColor = isDark ? '#F8FAFC' : '#0F172A';
  const subColor = isDark ? '#CBD5E1' : '#475569';
  const badgeBg = isDark ? 'rgba(99,102,241,0.20)' : 'rgba(79,70,229,0.10)';
  const badgeBorder = isDark ? 'rgba(129,140,248,0.45)' : 'rgba(79,70,229,0.25)';
  const badgeText = isDark ? '#A5B4FC' : '#4338CA';
  const frameBorder = isDark ? 'rgba(255,255,255,0.16)' : 'rgba(15,23,42,0.12)';
  const frameShellBg = isDark ? '#0B0F1A' : '#111827';

  const isHorizontalSplit = form.layout === 'split';
  const isFoldable = form.name === 'foldable';

  const h1Size = isHorizontalSplit ? '92px' : isFoldable ? '94px' : '72px';
  const subSize = isHorizontalSplit ? '36px' : isFoldable ? '36px' : '30px';
  const badgeSize = isHorizontalSplit ? '24px' : isFoldable ? '24px' : '21px';

  return `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  html, body {
    width: ${form.width}px;
    height: ${form.height}px;
    overflow: hidden;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Noto Sans", sans-serif;
    background: ${bgGradient};
    color: ${titleColor};
  }
  .canvas {
    width: 100%;
    height: 100%;
    display: flex;
    flex-direction: ${isHorizontalSplit ? 'row' : 'column'};
    align-items: center;
    justify-content: ${isHorizontalSplit ? 'space-between' : 'flex-start'};
    padding: ${isHorizontalSplit ? '88px 96px' : isFoldable ? '96px 88px 0 88px' : '84px 68px 0 68px'};
    gap: ${isHorizontalSplit ? '72px' : isFoldable ? '52px' : '44px'};
  }
  .copy {
    ${isHorizontalSplit ? 'flex: 0 0 860px; text-align: left; align-items: flex-start;' : 'width: 100%; text-align: center; align-items: center;'}
    display: flex;
    flex-direction: column;
    gap: 24px;
  }
  .badge {
    display: inline-flex;
    align-items: center;
    gap: 12px;
    padding: 12px 24px;
    border-radius: 999px;
    background: ${badgeBg};
    border: 2px solid ${badgeBorder};
    color: ${badgeText};
    font-size: ${badgeSize};
    font-weight: 800;
    letter-spacing: 0.08em;
  }
  h1 {
    font-size: ${h1Size};
    line-height: 1.08;
    font-weight: 900;
    letter-spacing: -0.025em;
    white-space: pre-line;
  }
  p.sub {
    font-size: ${subSize};
    line-height: 1.38;
    color: ${subColor};
    font-weight: 500;
    max-width: ${isHorizontalSplit ? '820px' : '900px'};
  }
  .stage {
    position: relative;
    flex: 1;
    width: 100%;
    min-height: 0;
    display: flex;
    align-items: ${isHorizontalSplit ? 'center' : 'flex-end'};
    justify-content: center;
  }
  .device-shell {
    background: ${frameShellBg};
    border: 4px solid ${frameBorder};
    border-radius: ${isHorizontalSplit ? '38px' : '46px 46px 0 0'};
    ${isHorizontalSplit ? 'border-radius: 38px;' : 'border-bottom: none;'}
    padding: ${isHorizontalSplit ? '16px' : '18px 18px 0 18px'};
    box-shadow: 0 36px 90px rgba(0, 0, 0, ${isDark ? '0.55' : '0.24'});
    max-height: 100%;
    max-width: 100%;
    display: flex;
    justify-content: center;
    overflow: hidden;
  }
  .device-shell img.screen {
    display: block;
    max-width: 100%;
    max-height: ${isHorizontalSplit ? '1380px' : isFoldable ? '1520px' : '1310px'};
    width: auto;
    height: auto;
    object-fit: contain;
    border-radius: ${isHorizontalSplit ? '24px' : '30px 30px 0 0'};
  }
  .widget-float {
    position: absolute;
    ${isHorizontalSplit ? 'left: -40px; bottom: 48px; width: 520px;' : 'right: 16px; bottom: 56px; width: 470px;'}
    border-radius: 30px;
    box-shadow: 0 28px 70px rgba(15, 23, 42, 0.35);
    border: 3px solid rgba(79, 70, 229, 0.45);
    overflow: hidden;
    background: #ffffff;
  }
  .widget-float img {
    display: block;
    width: 100%;
    height: auto;
  }
</style>
</head>
<body>
  <div class="canvas">
    <div class="copy">
      <div class="badge">
        <svg width="26" height="26" viewBox="0 0 108 108" fill="none">
          <rect width="108" height="108" rx="26" fill="#4F46E5"/>
          <path d="M54 22L28 35V53C28 69.5 39.1 84.8 54 88.5C68.9 84.8 80 69.5 80 53V35L54 22Z" fill="#FFFFFF" fill-opacity="0.22"/>
          <path d="M40 46H68M40 56H62M40 66H54" stroke="#FFFFFF" stroke-width="6" stroke-linecap="round"/>
          <circle cx="72" cy="70" r="8" fill="#38BDF8"/>
        </svg>
        <span>${slide.badge}</span>
      </div>
      <h1>${slide.title}</h1>
      <p class="sub">${slide.subtitle}</p>
    </div>
    <div class="stage">
      <div class="device-shell">
        <img class="screen" src="${mainUri}" alt="${slide.title}" />
      </div>
      ${widgetUri ? `<div class="widget-float"><img src="${widgetUri}" alt="SpacedRep Home Screen Widget" /></div>` : ''}
    </div>
  </div>
</body>
</html>`;
}

async function main() {
  const { chromium } = loadPlaywright();
  const browser = await chromium.launch({
    channel: 'msedge',
    headless: true,
    args: ['--no-sandbox'],
  });

  try {
    for (const form of FORM_FACTORS) {
      const outDir = path.join(OUT_BASE, form.name);
      fs.mkdirSync(outDir, { recursive: true });

      const context = await browser.newContext({
        viewport: { width: form.width, height: form.height },
        deviceScaleFactor: 1,
      });
      const page = await context.newPage();

      for (const slide of SLIDE_SPECS) {
        const html = buildSlideHtml(form, slide);
        await page.setContent(html, { waitUntil: 'load' });
        const outPath = path.join(outDir, slide.file);
        await page.screenshot({ path: outPath, type: 'png' });
        console.log(`Generated ${form.name}/${slide.file} (${form.width}x${form.height})`);
      }
      await context.close();
    }
  } finally {
    await browser.close();
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
