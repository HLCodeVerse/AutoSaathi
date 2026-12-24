"use client";

import React from "react";
import { Trash2, X } from "lucide-react";
import { Modal } from "./Modal";

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = "Delete",
  loading = false,
  onConfirm,
  onClose,
}: {
  open: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  loading?: boolean;
  onConfirm: () => void;
  onClose: () => void;
}) {
  return (
    <Modal
      open={open}
      onClose={onClose}
      title={title}
      size="sm"
      variant="center"
      footer={
        <>
          <button className="btn-secondary" onClick={onClose} disabled={loading}>
            <X className="h-4 w-4" />
            Cancel
          </button>
          <button className="btn-red" onClick={onConfirm} disabled={loading}>
            <Trash2 className="h-4 w-4" />
            {loading ? "Deleting..." : confirmLabel}
          </button>
        </>
      }
    >
      <div className="flex items-start gap-4">
        <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-red-600 text-white shadow-md shadow-red-600/25">
          <Trash2 className="h-5 w-5" />
        </div>
        <div>
          <p className="text-sm font-semibold text-zinc-950 dark:text-white">
            Please confirm this action
          </p>
          <p className="mt-1 text-sm leading-relaxed text-zinc-600 dark:text-zinc-400">
            {message}
          </p>
        </div>
      </div>
    </Modal>
  );
}
