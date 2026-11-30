import { tensor4d, setBackend, ready } from '@tensorflow/tfjs-core';
import '@tensorflow/tfjs-backend-cpu';
import { loadTFLiteModel, setWasmPath } from '@tensorflow/tfjs-tflite/dist/tf-tflite.min.js';

const modelDir = new URL(import.meta.env.BASE_URL + 'model/', location.href);
let modelPromise;

async function load() {
  await setBackend('cpu');
  await ready();
  setWasmPath(modelDir.href);
  return loadTFLiteModel(new URL('stinknet.tflite', modelDir).href, { numThreads: 1 });
}

export async function classify(image) {
  modelPromise ??= load().catch((error) => {
    modelPromise = undefined;
    throw error;
  });
  const model = await modelPromise;
  const size = 160;
  const canvas = document.createElement('canvas');
  canvas.width = canvas.height = size;
  const ctx = canvas.getContext('2d', { willReadFrequently: true });
  const side = Math.min(image.width, image.height);
  ctx.drawImage(image, (image.width - side) / 2, (image.height - side) / 2, side, side, 0, 0, size, size);
  const rgba = ctx.getImageData(0, 0, size, size).data;
  const rgb = new Float32Array(size * size * 3);
  for (let p = 0, i = 0; p < rgba.length; p += 4, i += 3) {
    rgb[i] = rgba[p];
    rgb[i + 1] = rgba[p + 1];
    rgb[i + 2] = rgba[p + 2];
  }
  const input = tensor4d(rgb, [1, size, size, 3], 'float32');
  let output;
  try {
    output = model.predict(input);
    const [score] = await output.data();
    if (!(score >= 0 && score <= 1)) throw new Error('Invalid model output');
    return score >= .85 ? 'Likely stinknet' : score <= .15 ? 'Likely another plant' : 'Unsure';
  } finally {
    output?.dispose();
    input.dispose();
  }
}
