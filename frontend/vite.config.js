import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

const v2Port = process.env.CAE_V2_API_PORT
if (v2Port && (!/^\d{1,5}$/.test(v2Port) || Number(v2Port) < 1 || Number(v2Port) > 65535)) {
  throw new Error('CAE_V2_API_PORT debe indicar un puerto local válido.')
}
const proxy = {
  ...(v2Port ? { '/api/v2': `http://127.0.0.1:${v2Port}` } : {}),
  '/api': 'http://127.0.0.1:8080',
}

export default defineConfig({
  plugins: [react()],
  server: { host: '127.0.0.1', port: 5173, proxy },
  preview: { host: '127.0.0.1', proxy },
})

