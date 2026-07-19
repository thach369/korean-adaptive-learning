/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        ink: '#172033',
        canvas: '#f5f7fb',
        brand: {
          50: '#ecfdf8',
          100: '#d1faee',
          500: '#10a37f',
          600: '#0b876a',
          700: '#086b56',
        },
      },
      boxShadow: {
        card: '0 12px 34px rgba(23, 32, 51, 0.07)',
      },
    },
  },
  plugins: [],
}
