/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        ink: '#19172c',
        canvas: '#f7f6ff',
        brand: {
          50: '#f1efff',
          100: '#e4dfff',
          200: '#cdc4ff',
          400: '#8b76ff',
          500: '#6d55f7',
          600: '#5840dc',
          700: '#4632b4',
          900: '#2a2165',
        },
        mint: '#35d2a2',
        coral: '#ff7d73',
        sunny: '#ffd166',
      },
      boxShadow: {
        card: '0 16px 42px rgba(53, 42, 118, 0.09)',
        lift: '0 20px 50px rgba(88, 64, 220, 0.18)',
      },
      animation: {
        float: 'float 4s ease-in-out infinite',
      },
      keyframes: {
        float: {
          '0%, 100%': { transform: 'translateY(0)' },
          '50%': { transform: 'translateY(-6px)' },
        },
      },
    },
  },
  plugins: [],
}
