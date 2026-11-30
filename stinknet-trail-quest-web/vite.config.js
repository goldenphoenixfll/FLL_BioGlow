import { defineConfig } from 'vite';
import { copyFileSync, globSync } from 'node:fs';
import { basename } from 'node:path';

for (const file of globSync('node_modules/@tensorflow/tfjs-tflite/wasm/tflite_web_api_cc*')) {
  copyFileSync(file, 'public/model/' + basename(file));
}
export default defineConfig({ base: './' });
