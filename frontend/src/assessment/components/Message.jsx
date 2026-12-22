const STYLES = {
  good: "bg-[#DDF5E9] text-[#0F6B47]",
  warning: "bg-[#FFE2BC] text-[#7A4200]",
};

export default function Message({ type = "warning", children }) {
  return (
    <p
      role={type === "good" ? "status" : "alert"}
      className={`rounded-xl px-5 py-4 text-sm font-semibold ${STYLES[type]}`}
    >
      {children}
    </p>
  );
}
