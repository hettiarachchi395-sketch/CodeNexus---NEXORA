// The small drawings on the class schedule.

export function CircuitPicture() {
  return (
    <svg viewBox="0 0 420 236" className="h-full w-full" aria-hidden="true">
      <path d="M92 137V79H145M234 79H315V114M315 174V202H92V137" fill="none" stroke="#27355f" strokeWidth="7" />
      <rect x="145" y="63" width="89" height="32" rx="14" fill="#dbb882" />
      {[160, 179, 198].map((x) => (
        <rect key={x} x={x} y="63" width="7" height="32" fill="#a23b30" />
      ))}
      <rect x="58" y="137" width="68" height="45" rx="8" fill="#27355f" />
      <text x="92" y="167" textAnchor="middle" fill="white" fontSize="22" fontWeight="700">5V</text>
      <circle cx="315" cy="148" r="58" fill="#ff3d5b" opacity="0.18" />
      <path d="M289 171v-29a26 26 0 0 1 52 0v29z" fill="#ff3d5b" />
    </svg>
  );
}

const box = "grid h-[60px] w-[104px] shrink-0 place-items-center rounded-xl text-sm font-bold";

export function CoursePicture({ courseName }) {
  if (courseName.startsWith("Python")) {
    return <span aria-hidden="true" className={`${box} mono bg-[#17223b] text-[#8fb4ff]`}>print()</span>;
  }
  if (courseName.startsWith("C++")) {
    return <span aria-hidden="true" className={`${box} bg-[#1f2f63] text-lg text-white`}>C++</span>;
  }
  return <span aria-hidden="true" className={`${box} bg-[#e2e9ff] text-[#3e5bde]`}>IoT</span>;
}
