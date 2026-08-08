/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        slate: {
          950: '#1E1E1E', // Main Background
          900: '#181818', // Sidebar, Header, Card backgrounds
          800: '#2D2D2D', // Thin borders
          700: '#3C3C3C', // Light boundaries / Active border
          600: '#5A5A5A',
          500: '#858585',
          400: '#A6A6A6',
          300: '#CCCCCC',
          200: '#D4D4D4', // Standard Text
          100: '#E0E0E0',
        },
        emerald: {
          600: '#1084E3', // Hover blue accent
          500: '#0078D4', // Accent Blue
          400: '#0078D4',
        }
      }
    },
  },
  plugins: [],
}
