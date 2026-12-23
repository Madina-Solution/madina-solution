import { redirect } from "next/navigation";

import { getSession } from "@/lib/auth/session";
import { AccountShell } from "./account-shell";

export const dynamic = "force-dynamic";

export default async function AccountLayout({ children }: { children: React.ReactNode }) {
  const session = await getSession();

  if (!session) {
    redirect("/login");
  }

  if (session.role !== "customer") {
    redirect("/admin");
  }

  return <AccountShell>{children}</AccountShell>;
}
