export function PageLoader() {
  return (
    <div className="min-h-screen flex items-center justify-center bg-[#FAF7F2]">
      <div className="flex flex-col items-center gap-4">
        <div className="w-12 h-12 rounded-full border-2 border-[#E8D5B7] border-t-[#C9A96E] animate-spin" />
        <p className="text-sm text-[#A8834A] font-medium tracking-widest uppercase">Carregando...</p>
      </div>
    </div>
  );
}
