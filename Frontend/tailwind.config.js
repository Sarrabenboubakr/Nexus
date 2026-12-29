/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        canvas: '#F6F8FB',
        surface: '#FFFFFF',
        ink: '#0F172A',
        muted: '#64748B',
        line: '#E2E8F0',
        tint: '#F1F5F9',
        sidebar: '#0F172A',
        accent: {
          DEFAULT: '#2563EB',
          hover: '#1D4ED8',
          soft: '#EFF6FF',
        },
        seal: {
          DEFAULT: '#059669',
          soft: '#ECFDF5',
        },
      },
      fontFamily: {
        display: ['"Plus Jakarta Sans"', '"Inter"', 'system-ui', 'sans-serif'],
        sans: ['"Inter"', 'system-ui', '-apple-system', 'sans-serif'],
        mono: ['ui-monospace', 'SFMono-Regular', 'Menlo', 'Consolas', 'monospace'],
      },
      boxShadow: {
        card: '0 1px 2px rgba(15,23,42,0.04), 0 4px 12px -4px rgba(15,23,42,0.05)',
        elevated: '0 20px 45px -16px rgba(15,23,42,0.16), 0 4px 14px -4px rgba(15,23,42,0.06)',
        glow: '0 0 0 1px rgba(37,99,235,0.15), 0 24px 60px -20px rgba(37,99,235,0.28)',
      },
    },
  },
  plugins: [],
};
