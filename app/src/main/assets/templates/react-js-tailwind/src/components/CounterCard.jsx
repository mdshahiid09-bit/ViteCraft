import React, { useState } from 'react';

export default function CounterCard() {
  const [count, setCount] = useState(0);

  return (
    <div className="rounded-2xl border border-cyan-500/30 bg-slate-900/80 p-6 shadow-xl">
      <p className="text-sm uppercase tracking-widest text-cyan-400">Interactive State</p>
      <div className="my-4 text-5xl font-bold text-white">{count}</div>
      <div className="flex gap-3">
        <button
          onClick={() => {
            console.log('Increment clicked:', count + 1);
            setCount(c => c + 1);
          }}
          className="rounded-xl bg-cyan-500 px-5 py-2.5 font-semibold text-slate-950 hover:bg-cyan-400 transition"
        >
          + Increment
        </button>
        <button
          onClick={() => setCount(0)}
          className="rounded-xl border border-violet-500/40 px-4 py-2.5 text-violet-300 hover:bg-violet-500/10 transition"
        >
          Reset
        </button>
      </div>
    </div>
  );
}
