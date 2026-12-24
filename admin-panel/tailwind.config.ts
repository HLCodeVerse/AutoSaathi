/** @type {import('tailwindcss').Config} */
const config = {
  darkMode: "class",
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      fontFamily: {
        sans: ["var(--font-inter)", "system-ui", "sans-serif"],
      },
      colors: {
        brand: {
          50: "#fff7ed",
          100: "#ffedd5",
          200: "#fed7aa",
          300: "#fdba74",
          400: "#fb923c",
          500: "#f97316",
          600: "#ea580c",
          700: "#c2410c",
          800: "#9a3412",
          900: "#7c2d12",
        },
        solar: {
          300: "#fde047",
          400: "#facc15",
          500: "#eab308",
        },
        obsidian: {
          900: "#111114",
          950: "#09090b",
        },
      },
      boxShadow: {
        soft: "0 2px 14px -2px rgba(9, 9, 11, 0.08), 0 1px 4px -1px rgba(9, 9, 11, 0.04)",
        card: "0 1px 3px 0 rgba(9, 9, 11, 0.06), 0 1px 2px -1px rgba(9, 9, 11, 0.04)",
        glow: "0 8px 30px -6px rgba(249, 115, 22, 0.35)",
      },
    },
  },
  plugins: [],
};

export default config;
