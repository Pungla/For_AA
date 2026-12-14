import { defineConfig, minimal2023Preset as preset } from '@vite-pwa/assets-generator/config';

// иконки генерируются командой npm run icons из public/logo.svg
export default defineConfig({
  headLinkOptions: {
    preset: '2023',
  },
  preset: {
    ...preset,
    maskable: { ...preset.maskable, resizeOptions: { background: '#2f5d8a' } },
    apple: { ...preset.apple, resizeOptions: { background: '#2f5d8a' } },
  },
  images: ['public/logo.svg'],
});
