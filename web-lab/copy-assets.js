import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const distDir = path.resolve(__dirname, 'dist');
const androidAssetsLab = path.resolve(__dirname, '../app/src/main/assets/lab');

try {
  const androidAssetsDir = path.resolve(__dirname, '../app/src/main/assets');
  if (fs.existsSync(androidAssetsDir)) {
    fs.mkdirSync(androidAssetsLab, { recursive: true });
    fs.cpSync(distDir, androidAssetsLab, { recursive: true });

    // Adapt index.html for Android WebView file:/// local asset protocol
    const androidIndexHtml = path.join(androidAssetsLab, 'index.html');
    if (fs.existsSync(androidIndexHtml)) {
      let content = fs.readFileSync(androidIndexHtml, 'utf8');
      content = content
        .replace(/src="\/assets\//g, 'src="./assets/')
        .replace(/href="\/assets\//g, 'href="./assets/')
        .replace(/src="\/cognito-debug\.apk"/g, 'src="./cognito-debug.apk"');
      fs.writeFileSync(androidIndexHtml, content, 'utf8');
    }
    console.log('[build] Synchronized dist -> app/src/main/assets/lab for Android runtime');
  }
} catch (err) {
  console.warn('[build] Note: Android assets copy skipped (safe for cloud environments):', err.message);
}
