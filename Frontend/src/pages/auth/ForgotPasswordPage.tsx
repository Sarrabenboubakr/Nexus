import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2 } from 'lucide-react';
import { AuthLayout } from '../../layouts/AuthLayout';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { useAuth } from '../../context/AuthContext';

export function ForgotPasswordPage() {
  const { forgotPassword } = useAuth();
  const [email, setEmail] = useState('');
  const [sentMessage, setSentMessage] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    try {
      const msg = await forgotPassword({ email });
      setSentMessage(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthLayout
      title="Reset password."
      subtitle="Enter your work email and we will send recovery instructions."
    >
      {sentMessage ? (
        <div className="rounded-2xl border border-emerald-200 bg-seal-soft p-6 space-y-3">
          <div className="flex items-center gap-2 text-seal font-semibold">
            <CheckCircle2 className="h-5 w-5" />
            Check your inbox
          </div>
          <p className="text-sm text-ink">{sentMessage}</p>
          <Link to="/login" className="inline-block pt-1 text-sm font-semibold text-accent hover:underline">
            Return to sign in
          </Link>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="space-y-4">
          <Input
            label="Work email"
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="name@company.com"
            required
          />
          <Button type="submit" loading={loading} className="w-full py-3 rounded-xl">
            Send reset link
          </Button>
          <p className="text-center text-sm text-muted pt-2">
            Remembered it?{' '}
            <Link to="/login" className="font-semibold text-accent hover:underline">
              Back to sign in
            </Link>
          </p>
        </form>
      )}
    </AuthLayout>
  );
}
