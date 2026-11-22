/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ["./src/**/*.{html,ts}"],
  theme: {
    extend: {
      colors: {
        canvas: "#FFFFFF",
        surface: "#F8FAFC",
        ink: "#0F172A",
        muted: "#64748B",
        line: "#E2E8F0",
        accent: "#2563EB"
      },
      fontFamily: {
        sans: ["Inter", "Segoe UI", "sans-serif"]
      }
    }
  },
  plugins: []
};
