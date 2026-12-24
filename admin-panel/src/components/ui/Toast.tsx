"use client";

import React, {
  createContext,
  useCallback,
  useContext,
  useState,
} from "react";
import { CheckCircle2, AlertCircle, Info, X } from "lucide-react";
import { cn } from "@/lib/utils";

type ToastType = "success" | "error" | "info";

interface ToastItem {
  id: number;
  type: ToastType;
  title: string;
  description?: string;
}

interface ToastContextValue {
  toast: (type: ToastType, title: string, description?: string) => void;
}

const ToastContext = createContext<ToastContextValue>({
  toast: () => {},
});

let counter = 0;

export function ToastProvider({ children }: { children: React.ReactNode }) {
  const [items, setItems] = useState<ToastItem[]>([]);

  const toast = useCallback(
    (type: ToastType, title: string, description?: string) => {
      const id = ++counter;
      setItems((prev) => [...prev, { id, type, title, description }]);
      setTimeout(() => {
        setItems((prev) => prev.filter((item) => item.id !== id));
      }, 4000);
    },
    []
  );

  const dismiss = (id: number) => {
    setItems((prev) => prev.filter((item) => item.id !== id));
  };

  return (
    <ToastContext.Provider value={{ toast }}>
      {children}
      <div className="pointer-events-none fixed bottom-5 right-5 z-[100] flex w-[calc(100%-2.5rem)] max-w-sm flex-col gap-2.5">
        {items.map((item) => (
          <div
            key={item.id}
            className="animate-toast-in pointer-events-auto relative overflow-hidden rounded-2xl border border-zinc-800 bg-obsidian-950/95 p-4 text-white shadow-2xl backdrop-blur-xl"
          >
            <div className="flex items-start gap-3">
              <div
                className={cn(
                  "flex h-8 w-8 shrink-0 items-center justify-center rounded-xl",
                  item.type === "success" && "bg-emerald-500/20 text-emerald-400",
                  item.type === "error" && "bg-red-500/20 text-red-400",
                  item.type === "info" && "bg-cyan-500/20 text-cyan-400"
                )}
              >
                {item.type === "success" && <CheckCircle2 className="h-4 w-4" />}
                {item.type === "error" && <AlertCircle className="h-4 w-4" />}
                {item.type === "info" && <Info className="h-4 w-4" />}
              </div>
              <div className="min-w-0 flex-1 pt-0.5">
                <p className="text-sm font-bold text-white">{item.title}</p>
                {item.description && (
                  <p className="mt-0.5 text-xs text-zinc-400">
                    {item.description}
                  </p>
                )}
              </div>
              <button
                onClick={() => dismiss(item.id)}
                className="rounded-lg p-1 text-zinc-500 transition hover:bg-zinc-800 hover:text-white"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            </div>
            {/* Auto-dismiss progress bar */}
            <div className="absolute bottom-0 left-0 right-0 h-1 bg-zinc-800">
              <div
                className={cn(
                  "animate-toast-progress h-full",
                  item.type === "success" && "bg-emerald-500",
                  item.type === "error" && "bg-red-500",
                  item.type === "info" && "bg-cyan-400"
                )}
              />
            </div>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  return useContext(ToastContext);
}
