/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        canvas: '#F8FAFC',
        surface: '#FFFFFF',
        line: '#E2E8F0',
        ink: { DEFAULT: '#0F172A', soft: '#334155', muted: '#64748B', faint: '#94A3B8' },
        primary: { DEFAULT: '#1E56A0', hover: '#163F78', soft: '#EAF1FA', ring: '#9DBBE3' },
        accent: { DEFAULT: '#E31E24', hover: '#B91C1C', soft: '#FEECEC' },
        success: { DEFAULT: '#10B981', soft: '#ECFDF5', ink: '#047857' },
        warning: { DEFAULT: '#F59E0B', soft: '#FFFBEB', ink: '#B45309' },
        danger: { DEFAULT: '#EF4444', soft: '#FEF2F2', ink: '#B91C1C' },
        info: { DEFAULT: '#0284C7', soft: '#F0F9FF', ink: '#0369A1' },
      },
      fontFamily: {
        sans: ['"Plus Jakarta Sans"', 'Inter', 'ui-sans-serif', 'system-ui', '"Segoe UI"', 'Roboto', 'sans-serif'],
        mono: ['ui-monospace', 'SFMono-Regular', 'Menlo', 'monospace'],
      },
      boxShadow: {
        card: '0 1px 2px rgba(15, 23, 42, 0.04), 0 1px 3px rgba(15, 23, 42, 0.06)',
        lift: '0 10px 30px -12px rgba(15, 23, 42, 0.25)',
        pop: '0 24px 60px -20px rgba(15, 23, 42, 0.45)',
      },
      borderRadius: { xl2: '1.25rem' },
      keyframes: {
        shimmer: { '100%': { transform: 'translateX(100%)' } },
      },
      animation: { shimmer: 'shimmer 1.4s infinite' },
    },
  },
  plugins: [],
}
