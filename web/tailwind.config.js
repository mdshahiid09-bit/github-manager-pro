/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        ghbg: '#0d1117',
        ghsurface: '#161b22',
        ghborder: '#30363d',
        ghaccent: '#58a6ff'
      }
    }
  },
  plugins: []
};
