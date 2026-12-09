/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        erp: {
          bg: '#FFFFFF',
          surface: '#F5F7F6',
          sidebar: '#172B35',
          sidebarHover: '#203844',
          green: '#21865B',
          greenDark: '#1A6B48',
          greenSoft: '#EAF5F0',
          yellow: '#E6B94D',
          yellowSoft: '#FDF7E7',
          text: '#253238',
          muted: '#718096',
          border: '#E5E9E7'
        }
      },
      fontFamily: {
        sans: ['"Inter"', '"Plus Jakarta Sans"', 'system-ui', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'monospace']
      }
    }
  },
  plugins: []
};
