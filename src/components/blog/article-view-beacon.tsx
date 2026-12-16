"use client";

import * as React from "react";

export function ArticleViewBeacon({ slug }: { slug: string }) {
  React.useEffect(() => {
    const key = `madina:viewed:${slug}`;
    try {
      if (window.sessionStorage.getItem(key) === "1") return;
      window.sessionStorage.setItem(key, "1");
    } catch {
      // sessionStorage may be unavailable in restricted contexts; still send once on mount.
    }

    void fetch(`/api/blog/${encodeURIComponent(slug)}/view`, {
      method: "POST",
      keepalive: true,
    }).catch(() => {});
  }, [slug]);

  return null;
}
