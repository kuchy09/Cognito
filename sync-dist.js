import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const sourceDir = path.resolve(__dirname, 'web-lab/dist');
const rootDist = path.resolve(__dirname, 'dist');
const rootPublic = path.resolve(__dirname, 'public');

try {
  if (fs.existsSync(sourceDir)) {
    // 1. Sync to root dist/ (Default output for Vercel Vite preset)
    fs.mkdirSync(rootDist, { recursive: true });
    fs.cpSync(sourceDir, rootDist, { recursive: true });
    console.log('[sync-dist] Copied web-lab/dist -> root dist/');

    // 2. Sync to root public/ (In case Vercel looks in public)
    if (fs.existsSync(rootPublic)) {
      fs.cpSync(sourceDir, rootPublic, { recursive: true });
      console.log('[sync-dist] Synchronized web-lab/dist -> root public/');
    }
  }
} catch (err) {
  console.warn('[sync-dist] Warning during dist sync:', err.message);
}
