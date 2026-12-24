"use client";

import React, { useEffect } from "react";
import { X } from "lucide-react";
import { cn } from "@/lib/utils";

interface ModalProps {
  open: boolean;
  onClose: () => void;
  title: string;
  subtitle?: string;
  children: React.ReactNode;
  footer?: React.ReactNode;
  size?: "sm" | "md" | "lg" | "xl";
  variant?: "drawer" | "center";
}

const centerSizes = {
  sm: "max-w-md",
  md: "max-w-lg",
  lg: "max-w-2xl",
  xl: "max-w-4xl",
};

const drawerSizes = {
  sm: "max-w-sm",
  md: "max-w-lg",
  lg: "max-w-2xl",
  xl: "max-w-3xl",
};

export function Modal({
  open,
  onClose,
  title,
  subtitle,
  children,
  footer,
  size = "md",
  variant = "drawer",
}: ModalProps) {
  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    document.body.style.overflow = "hidden";
    return () => {
      window.removeEventListener("keydown", onKey);
      document.body.style.overflow = "";
    };
  }, [open, onClose]);

  if (!open) return null;

  if (variant === "center") {
    return (
      <div className="fixed inset-0 z-50 flex items-end justify-center p-0 sm:items-center sm:p-4">
        <div
          className="animate-modal-backdrop fixed inset-0 bg-zinc-950/65 backdrop-blur-md"
          onClick={onClose}
        />
        <div
          role="dialog"
          aria-modal="true"
          className={cn(
            "animate-modal-panel relative z-10 flex max-h-[92vh] w-full flex-col overflow-hidden rounded-t-[28px] border border-zinc-200/80 bg-white shadow-[0_25px_60px_-15px_rgba(9,9,11,0.45)] sm:rounded-[24px] dark:border-zinc-800 dark:bg-obsidian-900",
            centerSizes[size]
          )}
        >
          {/* Yellow → Orange signature accent strip */}
          <div className="h-1.5 w-full shrink-0 bg-gradient-to-r from-yellow-400 via-orange-500 to-amber-500" />

          {/* Mobile drag indicator */}
          <div className="flex justify-center pt-2.5 sm:hidden">
            <span className="h-1.5 w-12 rounded-full bg-zinc-300 dark:bg-zinc-700" />
          </div>

          <div className="flex items-start justify-between gap-4 border-b border-zinc-100 px-6 py-4 dark:border-zinc-800">
            <div className="min-w-0">
              <h2 className="truncate text-lg font-extrabold tracking-tight text-zinc-950 dark:text-white">
                {title}
              </h2>
              {subtitle && (
                <p className="mt-0.5 truncate font-mono text-[11px] text-zinc-500 dark:text-zinc-400">
                  {subtitle}
                </p>
              )}
            </div>
            <button
              onClick={onClose}
              className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-zinc-100 text-zinc-600 transition hover:bg-zinc-950 hover:text-yellow-400 dark:bg-zinc-800 dark:text-zinc-300 dark:hover:bg-yellow-400 dark:hover:text-zinc-950"
              aria-label="Close"
            >
              <X className="h-4 w-4" />
            </button>
          </div>

          <div className="overflow-y-auto px-6 py-5">{children}</div>

          {footer && (
            <div className="flex flex-wrap items-center justify-end gap-2.5 border-t border-zinc-100 bg-zinc-50/90 px-6 py-4 dark:border-zinc-800 dark:bg-obsidian-950/80">
              {footer}
            </div>
          )}
        </div>
      </div>
    );
  }

  // Default: Modern Slide-Over Drawer (Desktop) / Bottom Sheet (Mobile)
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-end sm:items-stretch">
      <div
        className="animate-modal-backdrop fixed inset-0 bg-zinc-950/65 backdrop-blur-md"
        onClick={onClose}
      />
      <div
        role="dialog"
        aria-modal="true"
        className={cn(
          "animate-modal-panel sm:animate-drawer-in relative z-10 flex max-h-[92vh] w-full flex-col overflow-hidden rounded-t-[28px] border-t border-zinc-200/90 bg-white shadow-[0_0_60px_-10px_rgba(9,9,11,0.5)] sm:h-full sm:max-h-full sm:rounded-none sm:rounded-l-[24px] sm:border-l sm:border-t-0 dark:border-zinc-800 dark:bg-obsidian-900",
          drawerSizes[size]
        )}
      >
        {/* Yellow → Orange signature accent strip */}
        <div className="h-1.5 w-full shrink-0 bg-gradient-to-r from-yellow-400 via-orange-500 to-amber-500" />

        {/* Mobile drag handle */}
        <div className="flex justify-center pt-2.5 sm:hidden">
          <span className="h-1.5 w-12 rounded-full bg-zinc-300 dark:bg-zinc-700" />
        </div>

        {/* Sleek Obsidian Header */}
        <div className="flex items-start justify-between gap-4 border-b border-zinc-800/80 bg-obsidian-950 px-6 py-5 text-white">
          <div className="min-w-0">
            <h2 className="truncate text-lg font-extrabold tracking-tight text-white">
              {title}
            </h2>
            {subtitle && (
              <p className="mt-0.5 truncate font-mono text-[11px] text-yellow-400/90">
                {subtitle}
              </p>
            )}
          </div>
          <button
            onClick={onClose}
            className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-zinc-800 text-zinc-300 transition hover:bg-yellow-400 hover:text-zinc-950"
            aria-label="Close drawer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto px-6 py-6">{children}</div>

        {footer && (
          <div className="flex flex-wrap items-center justify-end gap-2.5 border-t border-zinc-200 bg-zinc-50 px-6 py-4 dark:border-zinc-800 dark:bg-obsidian-950">
            {footer}
          </div>
        )}
      </div>
    </div>
  );
}
