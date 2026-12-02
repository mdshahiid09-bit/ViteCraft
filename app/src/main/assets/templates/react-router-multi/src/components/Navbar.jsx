import React from 'react';
import { Link } from 'react-router-dom';

export default function Navbar() {
  return (
    <nav className="flex items-center justify-between border-b border-slate-800 bg-slate-900/90 px-5 py-4">
      <span className="font-bold text-cyan-400">ViteCraft Router</span>
      <div className="flex gap-4 text-sm">
        <Link to="/" className="text-slate-200 hover:text-cyan-400">Home</Link>
        <Link to="/about" className="text-slate-200 hover:text-violet-400">About</Link>
      </div>
    </nav>
  );
}
