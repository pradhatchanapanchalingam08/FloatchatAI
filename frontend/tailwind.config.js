/** Colors are CSS variables so one set of class names themes correctly in dark AND light mode. */
const v = (name) => `rgb(var(${name}) / <alpha-value>)`

/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        ink: v('--ink'),                       // white in dark mode, deep navy in light mode (borders, hovers, glass)
        abyss: { 950: '#050B14', 900: '#0B1E33', 800: '#0F2A47', 700: '#15395C' },
        surge: { 400: v('--surge-400'), 500: v('--surge-500'), 600: '#14B8A6', 700: '#0F9C8E' },
        coral: { 400: v('--coral-400'), 500: v('--coral-500'), 600: '#E5503F' },
        amber: { 400: v('--amber-400'), 500: v('--amber-500'), 600: '#D99C2E' },
        foam: { 50: v('--foam-50'), 100: v('--foam-100'), 300: v('--foam-300'), 500: v('--foam-500') },
      },
      fontFamily: {
        display: ['"Space Grotesk"', 'system-ui', 'sans-serif'],
        body: ['"Inter"', 'system-ui', 'sans-serif'],
        mono: ['"IBM Plex Mono"', 'ui-monospace', 'monospace'],
      },
      boxShadow: { glass: '0 8px 32px rgba(0,0,0,0.18)', 'glow-surge': '0 0 24px rgba(45,212,191,0.35)' },
      animation: { 'pulse-slow': 'pulse 3s cubic-bezier(0.4,0,0.6,1) infinite', drift: 'drift 10s ease-in-out infinite' },
      keyframes: { drift: { '0%,100%': { transform: 'translateY(0)' }, '50%': { transform: 'translateY(-8px)' } } },
    },
  },
  plugins: [],
}
