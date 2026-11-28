import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

const outputDirectory = process.env.VERCEL
  ? "dist"
  : "../app/src/main/assets/lab";

export default defineConfig({
  base: "./",
  plugins: [react()],
  build: {
    outDir: outputDirectory,
    emptyOutDir: true,
    sourcemap: false,
    target: "es2020",
  },
});
