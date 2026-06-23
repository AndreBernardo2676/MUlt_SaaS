import { Outlet } from 'react-router-dom';

export function AuthLayout() {
  return (
    <div className="min-h-screen flex">
      {/* Left panel - decorative */}
      <div className="hidden lg:flex lg:w-1/2 relative overflow-hidden">
        <img
          src="https://images.pexels.com/photos/3985329/pexels-photo-3985329.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2"
          alt="Aesthetic Clinic"
          className="absolute inset-0 w-full h-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-br from-[#3D2E22]/70 via-[#7A5A2A]/40 to-[#C9A96E]/30" />
        <div className="relative z-10 flex flex-col justify-end p-12">
          <p className="text-[#E8D5B7] text-xs uppercase tracking-[0.3em] font-medium mb-3">Sistema Premium</p>
          <h1 className="text-white text-4xl font-light leading-tight mb-4" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
            Gestão Completa<br />
            <span className="text-[#C9A96E]">para Clínicas</span>
          </h1>
          <p className="text-white/70 text-sm leading-relaxed max-w-xs">
            Automatize agendamentos, gerencie pacientes e expanda seu negócio com elegância.
          </p>
          <div className="flex gap-6 mt-8">
            {['Agendamento Online', 'WhatsApp Auto', 'Dashboard Pro'].map((f) => (
              <div key={f} className="text-center">
                <div className="w-1 h-1 rounded-full bg-[#C9A96E] mx-auto mb-2" />
                <p className="text-white/60 text-[10px] uppercase tracking-wider">{f}</p>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Right panel - form */}
      <div className="flex-1 flex items-center justify-center bg-[#FAF7F2] p-8">
        <div className="w-full max-w-md animate-fade-in">
          <Outlet />
        </div>
      </div>
    </div>
  );
}
