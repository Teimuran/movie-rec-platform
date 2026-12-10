/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        cinema: {
          ink: '#090b10',
          panel: '#11151e',
          soft: '#1a2130',
          line: '#283346',
          amber: '#f5b942',
          ember: '#e08d2d',
          ice: '#8ab4ff',
          muted: '#95a2b8',
        },
      },
      fontFamily: {
        sans: ['Inter', 'ui-sans-serif', 'system-ui', 'sans-serif'],
        display: ['"Playfair Display"', 'Georgia', 'serif'],
      },
      boxShadow: {
        glow: '0 0 0 1px rgba(245,185,66,.22), 0 18px 50px rgba(0,0,0,.35)',
      },
      backgroundImage: {
        'grain':
          "radial-gradient(circle at 20% 10%, rgba(245,185,66,.12), transparent 28%), radial-gradient(circle at 80% 0%, rgba(138,180,255,.10), transparent 24%)",
      },
    },
  },
  plugins: [],
};
