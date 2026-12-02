import React from 'react';
import CounterCard from './components/CounterCard.jsx';

export default function App() {
  return (
    <main className="min-h-screen bg-gradient-to-br from-slate-950 via-slate-900 to-violet-950 px-6 py-12">
      <div className="mx-auto max-w-md space-y-6">
        <span className="inline-block rounded-full border border-cyan-400/40 bg-cyan-500/10 px-3 py-1 text-xs font-medium text-cyan-300">
          Built with ViteCraft
        </span>
        <h1 className="text-4xl font-extrabold tracking-tight text-white">
          React + <span className="text-cyan-400">Tailwind</span> on Mobile
        </h1>
        <p className="text-slate-400">
          Edit <code className="text-violet-300">src/App.jsx</code> and save to trigger instant localhost live-reload.
        </p>
        <CounterCard />
      </div>
    </main>
  );
}
