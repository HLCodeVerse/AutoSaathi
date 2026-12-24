"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  LayoutDashboard,
  Users,
  GraduationCap,
  School,
  CalendarCheck,
  CreditCard,
  Wallet,
  MapPin,
  MessageSquare,
  Settings,
  Menu,
  X,
  Sun,
  Moon,
  LogOut,
  Bus,
  ChevronRight,
  Database,
  Zap,
  ArrowLeftRight,
  Loader2,
} from "lucide-react";
import { cn, initials } from "@/lib/utils";
import { useTheme } from "@/components/ui/ThemeProvider";

interface NavItem {
  label: string;
  href: string;
  icon: React.ComponentType<{ className?: string }>;
  badgeKey?: "pendingPayments";
}

const navGroups: { title: string; items: NavItem[] }[] = [
  {
    title: "Overview",
    items: [{ label: "Dashboard", href: "/", icon: LayoutDashboard }],
  },
  {
    title: "Operations",
    items: [
      { label: "Drivers", href: "/drivers", icon: Users },
      { label: "Students", href: "/students", icon: GraduationCap },
      { label: "Schools & Classes", href: "/schools", icon: School },
      { label: "Attendance", href: "/attendance", icon: CalendarCheck },
    ],
  },
  {
    title: "Revenue",
    items: [
      {
        label: "Subscriptions",
        href: "/subscriptions",
        icon: CreditCard,
        badgeKey: "pendingPayments",
      },
      { label: "Finance", href: "/finance", icon: Wallet },
      { label: "All Transactions", href: "/transactions", icon: ArrowLeftRight },
    ],
  },
  {
    title: "Platform",
    items: [
      { label: "Locations & AI", href: "/catalog", icon: MapPin },
      { label: "Messages", href: "/messages", icon: MessageSquare },
      { label: "Settings", href: "/settings", icon: Settings },
    ],
  },
];

interface UserInfo {
  email: string;
  name: string;
}

export function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const { theme, toggleTheme } = useTheme();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [pendingPayments, setPendingPayments] = useState(0);
  const [dbHealthy, setDbHealthy] = useState<boolean | null>(null);
  const [user, setUser] = useState<UserInfo | null>(null);
  const [activeMutations, setActiveMutations] = useState(0);

  // Automatic global spinner for ANY write operation (POST/PUT/PATCH/DELETE) on ANY page
  useEffect(() => {
    const origFetch = window.fetch.bind(window);
    window.fetch = async (input: RequestInfo | URL, init?: RequestInit) => {
      const method = (
        init?.method ||
        (input instanceof Request ? input.method : "GET")
      ).toUpperCase();
      const isMutation =
        method === "POST" ||
        method === "PUT" ||
        method === "PATCH" ||
        method === "DELETE";

      if (isMutation) {
        setActiveMutations((c) => c + 1);
      }
      try {
        return await origFetch(input, init);
      } finally {
        if (isMutation) {
          setActiveMutations((c) => Math.max(0, c - 1));
        }
      }
    };
    return () => {
      window.fetch = origFetch;
    };
  }, []);

  useEffect(() => {
    setSidebarOpen(false);
  }, [pathname]);

  useEffect(() => {
    let active = true;
    fetch("/api/auth/me")
      .then((r) => (r.ok ? r.json() : null))
      .then((data) => {
        if (active && data?.user) setUser(data.user);
      })
      .catch(() => {});

    fetch("/api/health")
      .then((r) => r.json())
      .then((data) => {
        if (!active) return;
        setDbHealthy(Boolean(data?.ok));
        if (typeof data?.pendingPayments === "number") {
          setPendingPayments(data.pendingPayments);
        }
      })
      .catch(() => {
        if (active) setDbHealthy(false);
      });

    return () => {
      active = false;
    };
  }, [pathname]);

  const handleLogout = async () => {
    await fetch("/api/auth/logout", { method: "POST" });
    router.push("/login");
    router.refresh();
  };

  const renderSidebarContent = () => (
    <div className="flex h-full flex-col bg-obsidian-950 text-zinc-100">
      {/* Brand Header */}
      <div className="flex h-16 shrink-0 items-center justify-between border-b border-zinc-800/90 px-5">
        <Link href="/" className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-yellow-400 to-orange-500 text-zinc-950 shadow-glow">
            <Bus className="h-5 w-5" />
          </div>
          <div className="leading-tight">
            <div className="text-sm font-extrabold tracking-tight text-white">
              Auto<span className="text-yellow-400">Saathi</span>
            </div>
            <div className="flex items-center gap-1 text-[10px] font-bold uppercase tracking-widest text-orange-400">
              <Zap className="h-2.5 w-2.5" /> Admin Studio
            </div>
          </div>
        </Link>
        <button
          onClick={() => setSidebarOpen(false)}
          className="rounded-lg p-1.5 text-zinc-400 hover:bg-zinc-800 hover:text-white lg:hidden"
          aria-label="Close navigation"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-5">
        {navGroups.map((group) => (
          <div key={group.title}>
            <div className="mb-2 px-3 text-[10px] font-bold uppercase tracking-[0.14em] text-zinc-500">
              {group.title}
            </div>
            <div className="space-y-1">
              {group.items.map((item) => {
                const Icon = item.icon;
                const isActive =
                  item.href === "/"
                    ? pathname === "/"
                    : pathname.startsWith(item.href);
                const badgeCount =
                  item.badgeKey === "pendingPayments" ? pendingPayments : 0;

                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    className={cn(
                      "group flex items-center justify-between rounded-xl px-3 py-2.5 text-sm font-semibold transition-all",
                      isActive
                        ? "bg-gradient-to-r from-yellow-400 to-orange-500 text-zinc-950 shadow-glow"
                        : "text-zinc-400 hover:bg-zinc-900 hover:text-white"
                    )}
                  >
                    <span className="flex items-center gap-3">
                      <Icon
                        className={cn(
                          "h-[18px] w-[18px] transition-colors",
                          isActive
                            ? "text-zinc-950"
                            : "text-zinc-500 group-hover:text-yellow-400"
                        )}
                      />
                      {item.label}
                    </span>
                    {badgeCount > 0 ? (
                      <span
                        className={cn(
                          "rounded-full px-2 py-0.5 text-[11px] font-bold",
                          isActive
                            ? "bg-zinc-950 text-yellow-400"
                            : "bg-orange-500 text-white"
                        )}
                      >
                        {badgeCount}
                      </span>
                    ) : (
                      isActive && (
                        <ChevronRight className="h-4 w-4 text-zinc-950/70" />
                      )
                    )}
                  </Link>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      {/* Footer Admin Profile */}
      <div className="shrink-0 border-t border-zinc-800/90 p-3">
        <div className="flex items-center gap-3 rounded-xl border border-zinc-800 bg-zinc-900/90 p-2.5">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-yellow-400 text-xs font-extrabold text-zinc-950">
            {initials(user?.name || "Admin")}
          </div>
          <div className="min-w-0 flex-1">
            <p className="truncate text-xs font-bold text-white">
              {user?.name || "Administrator"}
            </p>
            <p className="truncate text-[11px] text-zinc-400">
              {user?.email || "admin@autosaathi.app"}
            </p>
          </div>
          <button
            onClick={handleLogout}
            title="Sign out"
            className="rounded-lg bg-red-600/20 p-1.5 text-red-400 transition hover:bg-red-600 hover:text-white"
          >
            <LogOut className="h-4 w-4" />
          </button>
        </div>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-[#F6F6F4] dark:bg-obsidian-950">
      {/* Global Operation Spinner Pill (shows during any POST/PUT/PATCH/DELETE) */}
      {activeMutations > 0 && (
        <div className="fixed inset-x-0 top-4 z-[95] flex justify-center pointer-events-none">
          <div className="animate-toast-in flex items-center gap-2.5 rounded-full border border-yellow-400/60 bg-obsidian-950 px-5 py-2 text-xs font-bold text-white shadow-2xl">
            <Loader2 className="h-4 w-4 animate-spin text-yellow-400" />
            <span>Saving changes...</span>
          </div>
        </div>
      )}

      {/* Desktop Obsidian Sidebar */}
      <aside className="hidden w-64 shrink-0 border-r border-zinc-800 lg:fixed lg:inset-y-0 lg:flex lg:flex-col">
        {renderSidebarContent()}
      </aside>

      {/* Mobile Drawer */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <div
            className="fixed inset-0 bg-black/60 backdrop-blur-[2px]"
            onClick={() => setSidebarOpen(false)}
          />
          <aside className="fixed inset-y-0 left-0 w-72 max-w-[85vw] shadow-2xl">
            {renderSidebarContent()}
          </aside>
        </div>
      )}

      {/* Main Content */}
      <div className="flex min-w-0 flex-1 flex-col lg:pl-64">
        {/* Sticky White/Black Top Bar */}
        <header className="sticky top-0 z-30 flex h-16 shrink-0 items-center justify-between gap-4 border-b border-zinc-200/90 bg-white/90 px-4 backdrop-blur-md sm:px-6 lg:px-8 dark:border-zinc-800/90 dark:bg-obsidian-950/90">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSidebarOpen(true)}
              className="rounded-xl bg-zinc-950 p-2 text-yellow-400 lg:hidden dark:bg-yellow-400 dark:text-zinc-950"
              aria-label="Open menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="flex items-center gap-2 lg:hidden">
              <span className="text-sm font-extrabold tracking-tight text-zinc-950 dark:text-white">
                Auto<span className="text-orange-500">Saathi</span>
              </span>
            </div>
            <div className="hidden items-center gap-2 rounded-full border border-zinc-200 bg-zinc-100 px-3 py-1 text-xs font-semibold text-zinc-700 sm:flex dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-300">
              <Database className="h-3.5 w-3.5 text-orange-500" />
              <span
                className={cn(
                  "h-2 w-2 rounded-full",
                  dbHealthy === true && "bg-emerald-500",
                  dbHealthy === false && "bg-red-500",
                  dbHealthy === null && "animate-pulse bg-yellow-400"
                )}
              />
              {dbHealthy === true
                ? "Supabase Live"
                : dbHealthy === false
                  ? "DB Offline"
                  : "Connecting..."}
            </div>
          </div>

          <div className="flex items-center gap-2">
            <Link
              href="/subscriptions"
              className="btn-cyan hidden px-3 py-1.5 text-xs sm:inline-flex"
            >
              <CreditCard className="h-3.5 w-3.5" />
              Plans
            </Link>
            <button
              onClick={toggleTheme}
              className="rounded-xl border border-zinc-300 bg-white p-2 text-zinc-800 transition hover:border-orange-500 hover:text-orange-600 dark:border-zinc-700 dark:bg-zinc-900 dark:text-yellow-400 dark:hover:border-yellow-400"
              title="Toggle light/dark mode"
              aria-label="Toggle theme"
            >
              {theme === "dark" ? (
                <Sun className="h-4 w-4" />
              ) : (
                <Moon className="h-4 w-4" />
              )}
            </button>
            <button
              onClick={handleLogout}
              className="btn-red hidden px-3 py-1.5 text-xs sm:inline-flex"
            >
              <LogOut className="h-3.5 w-3.5" />
              Sign out
            </button>
          </div>
        </header>

        <main className="mx-auto w-full max-w-[1440px] flex-1 px-4 py-6 sm:px-6 lg:px-8">
          {children}
        </main>
      </div>
    </div>
  );
}
