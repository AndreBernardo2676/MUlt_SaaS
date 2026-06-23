import { supabase } from '@/lib/supabase';

export interface SendMessageParams {
  phone: string;
  message: string;
  clinic_id?: string;
  patient_id?: string;
}

export interface SendMessageResult {
  success: boolean;
  messageId?: string;
  error?: string;
}

export async function sendWhatsAppMessage(
  params: SendMessageParams
): Promise<SendMessageResult> {
  const { data: { session } } = await supabase.auth.getSession();
  if (!session) return { success: false, error: 'Não autenticado' };

  const url = `${import.meta.env.VITE_SUPABASE_URL}/functions/v1/send-whatsapp`;

  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${session.access_token}`,
      Apikey: import.meta.env.VITE_SUPABASE_ANON_KEY,
    },
    body: JSON.stringify(params),
  });

  const data = await response.json();

  if (!response.ok) {
    return { success: false, error: data.error ?? 'Erro ao enviar mensagem' };
  }

  return { success: true, messageId: data.messageId };
}
