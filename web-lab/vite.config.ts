import { fileURLToPath } from "node:url";
import { dirname, resolve } from "node:path";
import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

const projectRoot = dirname(fileURLToPath(import.meta.url));

export default defineConfig({
  base: "./",
  plugins: [react()],
  build: {
    outDir: resolve(projectRoot, "../app/src/main/assets/lab"),
    emptyOutDir: true,
    sourcemap: false,
    target: "es2020",
  },
});
