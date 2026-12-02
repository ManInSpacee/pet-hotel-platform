import { fileURLToPath } from 'node:url';
import { defineConfig, loadEnv } from 'vite';

const projectRoot = fileURLToPath(new URL('../', import.meta.url));

export default defineConfig(({ mode }) => {
  const { BACKEND_PORT = '8080' } = loadEnv(mode, projectRoot, 'BACKEND_PORT');
  return {
    server: {
      port: 5173,
      strictPort: true,
      proxy: { '/api': 'http://127.0.0.1:' + BACKEND_PORT },
    },
  };
});
