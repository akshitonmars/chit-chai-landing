/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        chai: {
          accent: '#FFCC00',
          accentText: '#8A6500',
          bg: '#FFFFFF',
          surface: '#F6F6F4',
          elevated: '#ECECE8',
          text: '#0D0D0D',
          muted: '#5A5A60',
        },
      },
      fontFamily: {
        sans: ['"Sora"', 'system-ui', '-apple-system', 'sans-serif'],
        display: ['"Sora"', 'system-ui', '-apple-system', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'ui-monospace', 'SFMono-Regular', 'monospace'],
      },
    },
  },
  plugins: [],
};
