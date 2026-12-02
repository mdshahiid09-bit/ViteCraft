import React, { useState } from 'react';

interface TaskItem {
  id: number;
  title: string;
  done: boolean;
}

export default function App(): React.ReactElement {
  const [tasks, setTasks] = useState<TaskItem[]>([
    { id: 1, title: 'Edit src/App.tsx', done: true },
    { id: 2, title: 'Preview on localhost in Chrome', done: false }
  ]);
  const [input, setInput] = useState<string>('');

  const addTask = () => {
    if (!input.trim()) return;
    setTasks([...tasks, { id: Date.now(), title: input.trim(), done: false }]);
    setInput('');
  };

  return (
    <div className="min-h-screen bg-slate-950 p-6 text-slate-100">
      <div className="mx-auto max-w-md space-y-5">
        <h1 className="text-3xl font-bold text-cyan-400">TypeScript Task App</h1>
        <div className="flex gap-2">
          <input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="New task..."
            className="flex-1 rounded-xl border border-slate-700 bg-slate-900 px-4 py-2 text-sm outline-none focus:border-cyan-400"
          />
          <button onClick={addTask} className="rounded-xl bg-violet-600 px-4 py-2 text-sm font-semibold">
            Add
          </button>
        </div>
        <ul className="space-y-2">
          {tasks.map(t => (
            <li
              key={t.id}
              onClick={() => setTasks(tasks.map(x => x.id === t.id ? { ...x, done: !x.done } : x))}
              className="flex cursor-pointer items-center justify-between rounded-xl border border-slate-800 bg-slate-900 px-4 py-3"
            >
              <span className={t.done ? 'line-through text-slate-500' : 'text-white'}>{t.title}</span>
              <span className="text-xs text-cyan-400">{t.done ? 'Done' : 'Open'}</span>
            </li>
          ))}
        </ul>
      </div>
    </div>
  );
}
