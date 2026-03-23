import type { Config } from "tailwindcss";

const config: Config = {
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          light: "#34D399", // emerald-400
          DEFAULT: "#10B981", // emerald-500
          dark: "#059669", // emerald-600
        },
        background: "#020617", // slate-950
        surface: "#0F172A",    // slate-900
        emerald: {
          400: "#34D399",
          500: "#10B981",
        }
      },
      boxShadow: {
        'grass-glow': '0 0 20px 2px rgba(16, 185, 129, 0.4)',
        'neon-emerald': '0 0 10px rgba(52, 211, 153, 0.5), 0 0 20px rgba(52, 211, 153, 0.3)',
      },
      animation: {
        'pulse-glow': 'pulse-glow 2s cubic-bezier(0.4, 0, 0.6, 1) infinite',
      },
      keyframes: {
        'pulse-glow': {
          '0%, 100%': { opacity: '1', boxShadow: '0 0 20px 2px rgba(16, 185, 129, 0.4)' },
          '50%': { opacity: '.7', boxShadow: '0 0 15px 1px rgba(16, 185, 129, 0.2)' },
        },
      },
    },
  },
  plugins: [],
};
export default config;
