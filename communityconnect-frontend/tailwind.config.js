/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      fontFamily: {
        sans: ["Inter", "ui-sans-serif", "system-ui", "sans-serif"],
      },
      colors: {
        primary: "#2563EB",
        "primary-soft": "#EFF6FF",
        canvas: "#F5F7FA",
        navy: "#142B49",
        accent: "#F59E0B",
      },
      boxShadow: {
        soft: "0 8px 24px rgba(20, 43, 73, 0.08)",
      },
    },
  },
  plugins: [],
};
