import { createContext, useContext, useEffect, useState, ReactNode } from 'react';
import { User, Session } from '@supabase/supabase-js';
import { supabase } from '@/lib/supabase';
import { Profile, Clinic } from '@/types';

interface AuthContextType {
  user: User | null;
  session: Session | null;
  profile: Profile | null;
  clinic: Clinic | null;
  loading: boolean;
  signIn: (email: string, password: string) => Promise<{ error: Error | null }>;
  signUp: (email: string, password: string, fullName: string) => Promise<{ error: Error | null }>;
  signOut: () => Promise<void>;
  updateProfile: (data: Partial<Profile>) => Promise<void>;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [session, setSession] = useState<Session | null>(null);
  const [profile, setProfile] = useState<Profile | null>(null);
  const [clinic, setClinic] = useState<Clinic | null>(null);
  const [loading, setLoading] = useState(true);

  async function loadProfile(userId: string) {
    const { data: profileData } = await supabase
      .from('profiles')
      .select('*')
      .eq('id', userId)
      .maybeSingle();

    if (profileData) {
      setProfile(profileData as Profile);
      if (profileData.clinic_id) {
        const { data: clinicData } = await supabase
          .from('clinics')
          .select('*')
          .eq('id', profileData.clinic_id)
          .maybeSingle();
        if (clinicData) setClinic(clinicData as Clinic);
      }
    }
  }

  useEffect(() => {
    supabase.auth.getSession().then(({ data: { session } }) => {
      setSession(session);
      setUser(session?.user ?? null);
      if (session?.user) {
        loadProfile(session.user.id).finally(() => setLoading(false));
      } else {
        setLoading(false);
      }
    });

    const { data: { subscription } } = supabase.auth.onAuthStateChange((_event, session) => {
      setSession(session);
      setUser(session?.user ?? null);
      if (session?.user) {
        (async () => {
          await loadProfile(session.user.id);
        })();
      } else {
        setProfile(null);
        setClinic(null);
      }
    });

    return () => subscription.unsubscribe();
  }, []);

  async function signIn(email: string, password: string) {
    const { error } = await supabase.auth.signInWithPassword({ email, password });
    return { error: error as Error | null };
  }

  async function signUp(email: string, password: string, fullName: string) {
    // Only send full_name in metadata — role is always set to 'admin' by the DB trigger
    const { data, error } = await supabase.auth.signUp({
      email,
      password,
      options: { data: { full_name: fullName } },
    });

    if (error) return { error: error as Error | null };

    if (data.user) {
      // Ensure profile row exists (DB trigger may have already created it).
      // Only update safe fields — never send role or clinic_id from the client.
      await supabase.from('profiles').upsert({
        id: data.user.id,
        email,
        full_name: fullName,
        // role is NOT sent — the DB trigger always defaults to 'admin'
      }, { onConflict: 'id' });

      // Create a clinic for this new admin user
      const { data: clinicData, error: clinicError } = await supabase
        .from('clinics')
        .insert({ name: `Clínica de ${fullName}`, email })
        .select('id')
        .maybeSingle();

      if (clinicError) return { error: clinicError as Error };

      if (clinicData) {
        await supabase
          .from('profiles')
          .update({ clinic_id: clinicData.id })
          .eq('id', data.user.id);
      }
    }

    return { error: null };
  }

  async function signOut() {
    await supabase.auth.signOut();
    setProfile(null);
    setClinic(null);
  }

  async function updateProfile(data: Partial<Profile>) {
    if (!user) return;
    // Strip protected fields — never allow the client to change role, id, or clinic_id
    // These are enforced at DB level too, but we add client-side protection as defence-in-depth
    const { role: _r, id: _i, clinic_id: _c, ...safeData } = data as Record<string, unknown>;
    await supabase.from('profiles').update(safeData).eq('id', user.id);
    await loadProfile(user.id);
  }

  async function refreshProfile() {
    if (user) await loadProfile(user.id);
  }

  return (
    <AuthContext.Provider value={{ user, session, profile, clinic, loading, signIn, signUp, signOut, updateProfile, refreshProfile }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
