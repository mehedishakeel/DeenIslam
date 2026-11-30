/** @type {import('tailwindcss').Config} */
module.exports = {
  darkMode: 'class',
  content: [
    './*.html',
    './articles/**/*.html',
    './js/**/*.js',
  ],
  theme: {
    extend: {
      colors: {
        primary: '#059669',
        primaryDark: '#047857',
        secondary: '#d97706',
        accentGold: '#f59e0b',
        brandIvory: '#fbfaf8',
      },
      fontFamily: {
        bengali: ['Noto Sans Bengali', 'sans-serif'],
        arabic: ['Amiri', 'serif'],
      },
    },
  },
  plugins: [],
};
