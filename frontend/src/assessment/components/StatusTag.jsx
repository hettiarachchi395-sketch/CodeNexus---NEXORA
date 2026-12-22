export default function StatusTag({ status }) {
  const published = status === "PUBLISHED";
  return (
    <span
      className={
        "rounded-full px-3 py-1 text-xs font-semibold " +
        (published ? "bg-[#DDF5E9] text-[#0F6B47]" : "bg-[#FFE2BC] text-[#7A4200]")
      }
    >
      {published ? "Published" : "Draft"}
    </span>
  );
}
