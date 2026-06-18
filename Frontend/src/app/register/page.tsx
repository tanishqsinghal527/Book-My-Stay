"use client";

import Link from "next/link";
import { useMutation } from "@tanstack/react-query";
import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { authApi } from "@/lib/api/auth";
import { getErrorMessage } from "@/lib/api/client";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

const schema = z.object({
  firstName: z.string().min(2),
  lastName: z.string().min(2),
  email: z.string().email(),
  password: z.string().min(6),
});

export default function RegisterPage() {
  const registerUser = useMutation({ mutationFn: authApi.register });
  const form = useForm<z.infer<typeof schema>>({ resolver: zodResolver(schema), defaultValues: { firstName: "", lastName: "", email: "", password: "" } });
  return (
    <div className="container flex min-h-[calc(100vh-8rem)] items-center justify-center py-10">
      <Card className="w-full max-w-lg">
        <CardHeader>
          <CardTitle>Create your BookMyStay account</CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={form.handleSubmit((values) => registerUser.mutate(values))} className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label>First name</Label>
              <Input {...form.register("firstName")} />
            </div>
            <div>
              <Label>Last name</Label>
              <Input {...form.register("lastName")} />
            </div>
            <div className="sm:col-span-2">
              <Label>Email</Label>
              <Input type="email" {...form.register("email")} />
            </div>
            <div className="sm:col-span-2">
              <Label>Password</Label>
              <Input type="password" {...form.register("password")} />
            </div>
            {registerUser.error ? <p className="text-sm text-destructive sm:col-span-2">{getErrorMessage(registerUser.error)}</p> : null}
            {registerUser.data ? <p className="text-sm text-emerald-700 sm:col-span-2">{registerUser.data.message}. You can login now.</p> : null}
            <Button className="sm:col-span-2" type="submit" disabled={registerUser.isPending}>
              Register
            </Button>
            <p className="text-center text-sm text-muted-foreground sm:col-span-2">
              Already registered? <Link className="font-semibold text-primary" href="/login">Login</Link>
            </p>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
