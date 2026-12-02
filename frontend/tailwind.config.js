/** @type {import('tailwindcss').Config} */
export default {
  content: [
    './index.html',
    './src/**/*.{js,ts,jsx,tsx}',
  ],
  theme: {
    extend: {
      colors: {
        cae: {
          navy: '#0C2D52',
          navyDark: '#081F39',
          blue: '#2B5D8C',
          blueSoft: '#DCEBF8',
          surfaceBlue: '#EDF4FB',
          surface: '#F8FBFF',
          ink: '#122842',
          muted: '#536880',
        },
      },
      boxShadow: {
        soft: '0 12px 36px rgba(12, 45, 82, 0.10)',
      },
    },
  },
  plugins: [],
}
