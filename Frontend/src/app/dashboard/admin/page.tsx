"use client";

import { useMutation } from "@tanstack/react-query";
import { authApi } from "@/lib/api/auth";
import { getErrorMessage } from "@/lib/api/client";
import { RoleGuard } from "@/components/auth/role-guard";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import type { UserRole } from "@/types/backend";

export default function AdminDashboardPage() {
  const assign = useMutation({ mutationFn: ({ email, role }: { email: string; role: UserRole }) => authApi.assignRole(email, role) });
  const remove = useMutation({ mutationFn: ({ email, role }: { email: string; role: UserRole }) => authApi.removeRole(email, role) });

  function submit(formData: FormData, action: "assign" | "remove") {
    const payload = { email: String(formData.get("email")), role: String(formData.get("role")) as UserRole };
    if (action === "assign") assign.mutate(payload);
    else remove.mutate(payload);
  }

  return (
    <RoleGuard roles={["ADMIN"]}>
      <div className="container py-8">
        <h1 className="text-3xl font-bold">Admin dashboard</h1>
        <p className="mt-1 text-muted-foreground">Manage roles using the Auth Service admin endpoints.</p>
        <Card className="mt-6 max-w-xl">
          <CardHeader>
            <CardTitle>User role management</CardTitle>
          </CardHeader>
          <CardContent>
            <form className="space-y-4">
              <div>
                <Label>Email</Label>
                <Input name="email" type="email" required />
              </div>
              <div>
                <Label>Role</Label>
                <Select name="role" defaultValue="HOST">
                  <SelectTrigger><SelectValue /></SelectTrigger>
                  <SelectContent>
                    <SelectItem value="GUEST">Guest</SelectItem>
                    <SelectItem value="HOST">Host</SelectItem>
                    <SelectItem value="ADMIN">Admin</SelectItem>
                  </SelectContent>
                </Select>
              </div>
              {(assign.error || remove.error) ? <p className="text-sm text-destructive">{getErrorMessage(assign.error ?? remove.error)}</p> : null}
              {(assign.data || remove.data) ? <p className="text-sm text-emerald-700">{assign.data ?? remove.data}</p> : null}
              <div className="flex gap-3">
                <Button formAction={(formData) => submit(formData, "assign")}>Assign role</Button>
                <Button variant="outline" formAction={(formData) => submit(formData, "remove")}>Remove role</Button>
              </div>
            </form>
          </CardContent>
        </Card>
      </div>
    </RoleGuard>
  );
}
