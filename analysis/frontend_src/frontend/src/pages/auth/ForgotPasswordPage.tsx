import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Sparkles, Loader as Loader2, ArrowLeft, Mail } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { useToast } from '@/hooks/use-toast';
import { Toaster } from '@/components/ui/toaster';

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [sent, setSent] = useState(false);
  const { toast } = useToast();

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setLoading(true);
    const { error } = await supabase.auth.resetPasswordForEmail(email, {
      redirectTo: `${window.location.origin}/reset-password`,
    });
    setLoading(false);
    if (error) {
      toast({ title: 'Erro', description: error.message, variant: 'destructive' });
    } else {
      setSent(true);
    }
  }

  return (
    <>
      <Toaster />
      <div>
        <div className="flex items-center gap-3 mb-8">
          <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-[#C9A96E] to-[#A8834A] flex items-center justify-center shadow-sm">
            <Sparkles className="w-5 h-5 text-white" />
          </div>
          <div>
            <p className="text-xs text-[#C9A96E] uppercase tracking-widest font-medium">Recuperação</p>
            <h1 className="text-2xl font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>Recuperar senha</h1>
          </div>
        </div>

        {sent ? (
          <div className="text-center py-8">
            <div className="w-16 h-16 rounded-full bg-[#F5EDE0] flex items-center justify-center mx-auto mb-4">
              <Mail className="w-8 h-8 text-[#C9A96E]" />
            </div>
            <h3 className="text-lg font-semibold text-[#3D2E22] mb-2">E-mail enviado!</h3>
            <p className="text-sm text-[#9A8170] mb-6">Verifique sua caixa de entrada e siga as instruções para redefinir sua senha.</p>
            <Link to="/login" className="text-sm text-[#C9A96E] hover:text-[#A8834A] font-medium flex items-center justify-center gap-2">
              <ArrowLeft className="w-3.5 h-3.5" /> Voltar ao login
            </Link>
          </div>
        ) : (
          <>
            <p className="text-sm text-[#9A8170] mb-6">Informe seu e-mail e enviaremos um link para redefinir sua senha.</p>
            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-[#5A4535] mb-1.5">E-mail</label>
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="seu@email.com"
                  required
                  className="w-full px-4 py-3 rounded-xl border border-[#E8DDD0] bg-white text-[#3D2E22] placeholder-[#BBA898] focus:outline-none focus:border-[#C9A96E] focus:ring-2 focus:ring-[#C9A96E]/20 transition-all"
                />
              </div>
              <button
                type="submit"
                disabled={loading}
                className="w-full py-3 rounded-xl bg-gradient-to-r from-[#C9A96E] to-[#A8834A] text-white font-medium hover:from-[#B8985D] hover:to-[#976F39] disabled:opacity-60 transition-all shadow-sm hover:shadow-md flex items-center justify-center gap-2"
              >
                {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : null}
                {loading ? 'Enviando...' : 'Enviar link'}
              </button>
            </form>
            <div className="text-center mt-6">
              <Link to="/login" className="text-sm text-[#9A8170] hover:text-[#C9A96E] flex items-center justify-center gap-1.5 transition-colors">
                <ArrowLeft className="w-3.5 h-3.5" /> Voltar ao login
              </Link>
            </div>
          </>
        )}
      </div>
    </>
  );
}
