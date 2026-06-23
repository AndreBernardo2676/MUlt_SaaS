import { useEffect, useState, useRef } from 'react';
import { ShoppingBag, Plus, Search, Pencil, Trash2, X, Package, TrendingUp, ChevronDown, CircleAlert as AlertCircle, Check, ShoppingCart } from 'lucide-react';
import { supabase } from '@/lib/supabase';
import { useAuth } from '@/contexts/AuthContext';
import { Header } from '@/components/layout/Header';
import { Product, ProductSale, Patient } from '@/types';

// ─── Helpers ─────────────────────────────────────────────────────────────────
function fmtCurrency(n: number) {
  return n.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}
function fmtDate(iso: string) {
  return new Date(iso + 'T12:00:00').toLocaleDateString('pt-BR');
}

// ─── Modal wrapper ────────────────────────────────────────────────────────────
function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: React.ReactNode }) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm p-4">
      <div className="bg-white rounded-2xl shadow-xl w-full max-w-md max-h-[90vh] flex flex-col">
        <div className="flex items-center justify-between px-6 py-4 border-b border-[#F0E8DA]">
          <h2 className="font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif', fontSize: '1.15rem' }}>
            {title}
          </h2>
          <button onClick={onClose} className="p-1.5 rounded-lg text-[#9A8170] hover:text-[#3D2E22] hover:bg-[#F5EDE0] transition-colors">
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="overflow-y-auto flex-1 px-6 py-5">{children}</div>
      </div>
    </div>
  );
}

// ─── Field ───────────────────────────────────────────────────────────────────
function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="space-y-1.5">
      <label className="text-xs font-medium text-[#7A6A5A] uppercase tracking-wide">{label}</label>
      {children}
    </div>
  );
}

const inputCls = 'w-full px-3.5 py-2.5 rounded-xl border border-[#E8D5B7] bg-[#FAF7F2] text-sm text-[#3D2E22] placeholder-[#C4B49A] focus:outline-none focus:ring-2 focus:ring-[#C9A96E]/30 focus:border-[#C9A96E] transition-all';

// ─── Types ───────────────────────────────────────────────────────────────────
type Tab = 'products' | 'sales';

interface ProductForm {
  name: string;
  description: string;
  price: string;
  stock: string;
}

interface SaleForm {
  patient_id: string;
  product_id: string;
  quantity: string;
  notes: string;
}

const emptyProductForm: ProductForm = { name: '', description: '', price: '', stock: '' };
const emptySaleForm: SaleForm = { patient_id: '', product_id: '', quantity: '1', notes: '' };

// ─── Main ─────────────────────────────────────────────────────────────────────
export function ProductsPage() {
  const { profile } = useAuth();
  const clinicId = profile?.clinic_id ?? '';

  const [tab, setTab] = useState<Tab>('products');

  // Products state
  const [products, setProducts] = useState<Product[]>([]);
  const [prodLoading, setProdLoading] = useState(true);
  const [prodSearch, setProdSearch] = useState('');
  const [showProductModal, setShowProductModal] = useState(false);
  const [editProduct, setEditProduct] = useState<Product | null>(null);
  const [productForm, setProductForm] = useState<ProductForm>(emptyProductForm);
  const [prodSaving, setProdSaving] = useState(false);
  const [prodError, setProdError] = useState('');

  // Sales state
  const [sales, setSales] = useState<ProductSale[]>([]);
  const [salesLoading, setSalesLoading] = useState(true);
  const [showSaleModal, setShowSaleModal] = useState(false);
  const [saleForm, setSaleForm] = useState<SaleForm>(emptySaleForm);
  const [saleSaving, setSaleSaving] = useState(false);
  const [saleError, setSaleError] = useState('');
  const [patients, setPatients] = useState<Patient[]>([]);
  const [saleTotal, setSaleTotal] = useState(0);
  const [deleteConfirm, setDeleteConfirm] = useState<string | null>(null);
  const deleteTimer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    if (!clinicId) return;
    loadProducts();
    loadSales();
    loadPatients();
  }, [clinicId]);

  // Recalculate sale total live
  useEffect(() => {
    const prod = products.find(p => p.id === saleForm.product_id);
    const qty  = parseInt(saleForm.quantity, 10) || 0;
    setSaleTotal(prod ? prod.price * qty : 0);
  }, [saleForm.product_id, saleForm.quantity, products]);

  async function loadProducts() {
    setProdLoading(true);
    const { data } = await supabase
      .from('products')
      .select('*')
      .eq('clinic_id', clinicId)
      .eq('active', true)
      .order('name');
    setProducts((data as Product[]) ?? []);
    setProdLoading(false);
  }

  async function loadSales() {
    setSalesLoading(true);
    const { data } = await supabase
      .from('product_sales')
      .select('*, patient:patients(full_name, name), product:products(name, price)')
      .eq('clinic_id', clinicId)
      .order('created_at', { ascending: false })
      .limit(100);
    setSales((data as ProductSale[]) ?? []);
    setSalesLoading(false);
  }

  async function loadPatients() {
    const { data } = await supabase
      .from('patients')
      .select('id, full_name, name, phone')
      .eq('clinic_id', clinicId)
      .eq('active', true)
      .order('full_name');
    setPatients((data as Patient[]) ?? []);
  }

  // ── Product CRUD ───────────────────────────────────────────────────────────
  function openNewProduct() {
    setEditProduct(null);
    setProductForm(emptyProductForm);
    setProdError('');
    setShowProductModal(true);
  }

  function openEditProduct(p: Product) {
    setEditProduct(p);
    setProductForm({ name: p.name, description: p.description ?? '', price: String(p.price), stock: String(p.stock) });
    setProdError('');
    setShowProductModal(true);
  }

  async function saveProduct() {
    const name  = productForm.name.trim();
    const price = parseFloat(productForm.price);
    const stock = parseInt(productForm.stock, 10);
    if (!name)       { setProdError('O nome é obrigatório.'); return; }
    if (isNaN(price) || price < 0) { setProdError('Preço inválido.'); return; }
    if (isNaN(stock) || stock < 0) { setProdError('Estoque inválido.'); return; }
    setProdSaving(true);
    setProdError('');
    const payload = { clinic_id: clinicId, name, description: productForm.description.trim(), price, stock };
    const { error } = editProduct
      ? await supabase.from('products').update({ ...payload, updated_at: new Date().toISOString() }).eq('id', editProduct.id)
      : await supabase.from('products').insert(payload);
    if (error) { setProdError(error.message); setProdSaving(false); return; }
    setProdSaving(false);
    setShowProductModal(false);
    loadProducts();
  }

  async function deleteProduct(id: string) {
    if (deleteConfirm !== id) {
      setDeleteConfirm(id);
      if (deleteTimer.current) clearTimeout(deleteTimer.current);
      deleteTimer.current = setTimeout(() => setDeleteConfirm(null), 3000);
      return;
    }
    await supabase.from('products').update({ active: false, updated_at: new Date().toISOString() }).eq('id', id);
    setDeleteConfirm(null);
    loadProducts();
  }

  // ── Sales ──────────────────────────────────────────────────────────────────
  function openNewSale() {
    setSaleForm(emptySaleForm);
    setSaleError('');
    setShowSaleModal(true);
  }

  async function saveSale() {
    const qty = parseInt(saleForm.quantity, 10);
    if (!saleForm.product_id)  { setSaleError('Selecione um produto.'); return; }
    if (isNaN(qty) || qty < 1) { setSaleError('Quantidade inválida.'); return; }
    const prod = products.find(p => p.id === saleForm.product_id);
    if (prod && qty > prod.stock) { setSaleError(`Estoque insuficiente. Disponível: ${prod.stock}`); return; }
    setSaleSaving(true);
    setSaleError('');
    const { error } = await supabase.from('product_sales').insert({
      clinic_id:  clinicId,
      product_id: saleForm.product_id,
      patient_id: saleForm.patient_id || null,
      quantity:   qty,
      unit_price: prod?.price ?? 0,
      sale_date:  new Date().toISOString().split('T')[0],
      notes:      saleForm.notes.trim(),
      created_by: profile?.id ?? null,
    });
    if (error) { setSaleError(error.message); setSaleSaving(false); return; }
    setSaleSaving(false);
    setShowSaleModal(false);
    loadProducts();
    loadSales();
  }

  // ── Filtered lists ─────────────────────────────────────────────────────────
  const filteredProducts = products.filter(p =>
    p.name.toLowerCase().includes(prodSearch.toLowerCase())
  );

  const totalRevenue = sales.reduce((s, sale) => s + Number(sale.total_price ?? 0), 0);

  return (
    <div>
      <Header title="Produtos & Vendas" subtitle="Gerencie seu catálogo e registre vendas" />

      <div className="p-6 space-y-6">
        {/* Summary strip */}
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          {[
            { label: 'Produtos ativos',    value: prodLoading ? '—' : products.length,          icon: <Package className="w-5 h-5" />,     bg: 'bg-amber-50',   ic: 'text-amber-600' },
            { label: 'Vendas registradas', value: salesLoading ? '—' : sales.length,            icon: <ShoppingCart className="w-5 h-5" />, bg: 'bg-blue-50',    ic: 'text-blue-500' },
            { label: 'Receita total',      value: salesLoading ? '—' : fmtCurrency(totalRevenue), icon: <TrendingUp className="w-5 h-5" />,  bg: 'bg-emerald-50', ic: 'text-emerald-600' },
            { label: 'Estoque baixo',      value: prodLoading ? '—' : products.filter(p => p.stock <= 3).length, icon: <AlertCircle className="w-5 h-5" />, bg: 'bg-red-50', ic: 'text-red-400' },
          ].map((c, i) => (
            <div key={i} className="bg-white rounded-2xl p-5 shadow-sm border border-[#F0E8DA] flex items-center gap-4">
              <div className={`w-11 h-11 rounded-xl ${c.bg} flex items-center justify-center flex-shrink-0`}>
                <span className={c.ic}>{c.icon}</span>
              </div>
              <div>
                <p className="text-xs text-[#9A8170]">{c.label}</p>
                <p className="text-xl font-semibold text-[#3D2E22]" style={{ fontFamily: 'Cormorant Garamond, serif' }}>{c.value}</p>
              </div>
            </div>
          ))}
        </div>

        {/* Tabs */}
        <div className="bg-white rounded-2xl shadow-sm border border-[#F0E8DA] overflow-hidden">
          <div className="flex border-b border-[#F0E8DA]">
            {(['products', 'sales'] as Tab[]).map(t => (
              <button
                key={t}
                onClick={() => setTab(t)}
                className={`flex-1 py-3.5 text-sm font-medium transition-colors ${
                  tab === t
                    ? 'text-[#A8834A] border-b-2 border-[#C9A96E] bg-[#FAF7F2]'
                    : 'text-[#9A8170] hover:text-[#3D2E22] hover:bg-[#FAF7F2]/50'
                }`}
              >
                {t === 'products' ? 'Catálogo de Produtos' : 'Histórico de Vendas'}
              </button>
            ))}
          </div>

          {/* Products tab */}
          {tab === 'products' && (
            <div>
              <div className="px-6 py-4 flex items-center gap-3 border-b border-[#F0E8DA]">
                <div className="flex-1 relative">
                  <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-[#C4B49A]" />
                  <input
                    value={prodSearch}
                    onChange={e => setProdSearch(e.target.value)}
                    placeholder="Buscar produto..."
                    className="w-full pl-9 pr-4 py-2 rounded-xl border border-[#E8D5B7] bg-[#FAF7F2] text-sm text-[#3D2E22] placeholder-[#C4B49A] focus:outline-none focus:ring-2 focus:ring-[#C9A96E]/30 focus:border-[#C9A96E] transition-all"
                  />
                </div>
                <button
                  onClick={openNewProduct}
                  className="flex items-center gap-2 px-4 py-2 rounded-xl bg-[#3D2E22] text-white text-sm font-medium hover:bg-[#4E3A2A] transition-colors"
                >
                  <Plus className="w-4 h-4" /> Novo Produto
                </button>
              </div>

              {prodLoading ? (
                <div className="py-16 text-center text-[#9A8170] text-sm">Carregando...</div>
              ) : filteredProducts.length === 0 ? (
                <div className="py-16 text-center">
                  <ShoppingBag className="w-10 h-10 text-[#E8D5B7] mx-auto mb-3" />
                  <p className="text-sm text-[#9A8170]">Nenhum produto cadastrado</p>
                  <button onClick={openNewProduct} className="mt-3 text-xs text-[#C9A96E] hover:underline">Adicionar primeiro produto</button>
                </div>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="bg-[#FAF7F2] text-[#9A8170] text-xs uppercase tracking-wide">
                        <th className="px-6 py-3 text-left font-medium">Produto</th>
                        <th className="px-4 py-3 text-right font-medium">Preço</th>
                        <th className="px-4 py-3 text-right font-medium">Estoque</th>
                        <th className="px-4 py-3 text-right font-medium">Ações</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#F8F3ED]">
                      {filteredProducts.map(p => (
                        <tr key={p.id} className="hover:bg-[#FAF7F2] transition-colors">
                          <td className="px-6 py-3.5">
                            <p className="font-medium text-[#3D2E22]">{p.name}</p>
                            {p.description && <p className="text-xs text-[#9A8170] mt-0.5 truncate max-w-xs">{p.description}</p>}
                          </td>
                          <td className="px-4 py-3.5 text-right font-medium text-[#3D2E22]">{fmtCurrency(p.price)}</td>
                          <td className="px-4 py-3.5 text-right">
                            <span className={`font-semibold ${p.stock <= 3 ? 'text-red-500' : p.stock <= 10 ? 'text-amber-500' : 'text-emerald-600'}`}>
                              {p.stock}
                            </span>
                          </td>
                          <td className="px-4 py-3.5 text-right">
                            <div className="flex items-center justify-end gap-2">
                              <button
                                onClick={() => openEditProduct(p)}
                                className="p-1.5 rounded-lg text-[#9A8170] hover:text-[#3D2E22] hover:bg-[#F5EDE0] transition-colors"
                              >
                                <Pencil className="w-3.5 h-3.5" />
                              </button>
                              <button
                                onClick={() => deleteProduct(p.id)}
                                className={`p-1.5 rounded-lg transition-colors ${
                                  deleteConfirm === p.id
                                    ? 'bg-red-100 text-red-600'
                                    : 'text-[#9A8170] hover:text-red-500 hover:bg-red-50'
                                }`}
                                title={deleteConfirm === p.id ? 'Clique novamente para confirmar' : 'Excluir'}
                              >
                                {deleteConfirm === p.id ? <Check className="w-3.5 h-3.5" /> : <Trash2 className="w-3.5 h-3.5" />}
                              </button>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          )}

          {/* Sales tab */}
          {tab === 'sales' && (
            <div>
              <div className="px-6 py-4 flex items-center justify-between border-b border-[#F0E8DA]">
                <p className="text-sm text-[#9A8170]">{sales.length} venda{sales.length !== 1 ? 's' : ''} registrada{sales.length !== 1 ? 's' : ''}</p>
                <button
                  onClick={openNewSale}
                  className="flex items-center gap-2 px-4 py-2 rounded-xl bg-[#3D2E22] text-white text-sm font-medium hover:bg-[#4E3A2A] transition-colors"
                >
                  <Plus className="w-4 h-4" /> Nova Venda
                </button>
              </div>

              {salesLoading ? (
                <div className="py-16 text-center text-[#9A8170] text-sm">Carregando...</div>
              ) : sales.length === 0 ? (
                <div className="py-16 text-center">
                  <ShoppingCart className="w-10 h-10 text-[#E8D5B7] mx-auto mb-3" />
                  <p className="text-sm text-[#9A8170]">Nenhuma venda registrada</p>
                  <button onClick={openNewSale} className="mt-3 text-xs text-[#C9A96E] hover:underline">Registrar primeira venda</button>
                </div>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm">
                    <thead>
                      <tr className="bg-[#FAF7F2] text-[#9A8170] text-xs uppercase tracking-wide">
                        <th className="px-6 py-3 text-left font-medium">Data</th>
                        <th className="px-4 py-3 text-left font-medium">Produto</th>
                        <th className="px-4 py-3 text-left font-medium">Paciente</th>
                        <th className="px-4 py-3 text-right font-medium">Qtd</th>
                        <th className="px-4 py-3 text-right font-medium">Total</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#F8F3ED]">
                      {sales.map(s => {
                        const pat = s.patient as any;
                        const patName = pat?.full_name || pat?.name || '—';
                        const prodName = (s.product as any)?.name ?? '—';
                        return (
                          <tr key={s.id} className="hover:bg-[#FAF7F2] transition-colors">
                            <td className="px-6 py-3.5 text-[#7A6A5A]">{fmtDate(s.sale_date)}</td>
                            <td className="px-4 py-3.5 font-medium text-[#3D2E22]">{prodName}</td>
                            <td className="px-4 py-3.5 text-[#7A6A5A]">{patName}</td>
                            <td className="px-4 py-3.5 text-right text-[#3D2E22]">{s.quantity}</td>
                            <td className="px-4 py-3.5 text-right font-semibold text-[#A8834A]">{fmtCurrency(Number(s.total_price))}</td>
                          </tr>
                        );
                      })}
                    </tbody>
                    <tfoot>
                      <tr className="bg-[#FAF7F2] border-t-2 border-[#E8D5B7]">
                        <td colSpan={4} className="px-6 py-3 text-xs font-semibold text-[#7A6A5A] uppercase tracking-wide">Total geral</td>
                        <td className="px-4 py-3 text-right font-bold text-[#3D2E22]">{fmtCurrency(totalRevenue)}</td>
                      </tr>
                    </tfoot>
                  </table>
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* Product modal */}
      {showProductModal && (
        <Modal title={editProduct ? 'Editar Produto' : 'Novo Produto'} onClose={() => setShowProductModal(false)}>
          <div className="space-y-4">
            <Field label="Nome do produto *">
              <input
                value={productForm.name}
                onChange={e => setProductForm(f => ({ ...f, name: e.target.value }))}
                placeholder="Ex: Creme hidratante premium"
                className={inputCls}
              />
            </Field>
            <Field label="Descrição">
              <textarea
                value={productForm.description}
                onChange={e => setProductForm(f => ({ ...f, description: e.target.value }))}
                placeholder="Descrição opcional..."
                rows={2}
                className={inputCls + ' resize-none'}
              />
            </Field>
            <div className="grid grid-cols-2 gap-4">
              <Field label="Preço (R$) *">
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={productForm.price}
                  onChange={e => setProductForm(f => ({ ...f, price: e.target.value }))}
                  placeholder="0,00"
                  className={inputCls}
                />
              </Field>
              <Field label="Estoque *">
                <input
                  type="number"
                  min="0"
                  step="1"
                  value={productForm.stock}
                  onChange={e => setProductForm(f => ({ ...f, stock: e.target.value }))}
                  placeholder="0"
                  className={inputCls}
                />
              </Field>
            </div>

            {prodError && (
              <div className="flex items-center gap-2 p-3 rounded-xl bg-red-50 border border-red-100 text-sm text-red-600">
                <AlertCircle className="w-4 h-4 flex-shrink-0" /> {prodError}
              </div>
            )}

            <div className="flex gap-3 pt-2">
              <button
                onClick={() => setShowProductModal(false)}
                className="flex-1 py-2.5 rounded-xl border border-[#E8D5B7] text-sm text-[#7A6A5A] hover:bg-[#FAF7F2] transition-colors"
              >
                Cancelar
              </button>
              <button
                onClick={saveProduct}
                disabled={prodSaving}
                className="flex-1 py-2.5 rounded-xl bg-[#3D2E22] text-white text-sm font-medium hover:bg-[#4E3A2A] disabled:opacity-50 transition-colors"
              >
                {prodSaving ? 'Salvando...' : 'Salvar'}
              </button>
            </div>
          </div>
        </Modal>
      )}

      {/* Sale modal */}
      {showSaleModal && (
        <Modal title="Registrar Venda" onClose={() => setShowSaleModal(false)}>
          <div className="space-y-4">
            <Field label="Produto *">
              <div className="relative">
                <select
                  value={saleForm.product_id}
                  onChange={e => setSaleForm(f => ({ ...f, product_id: e.target.value }))}
                  className={inputCls + ' appearance-none pr-8'}
                >
                  <option value="">Selecione um produto</option>
                  {products.map(p => (
                    <option key={p.id} value={p.id} disabled={p.stock === 0}>
                      {p.name} — {fmtCurrency(p.price)} {p.stock === 0 ? '(sem estoque)' : `(${p.stock} un.)`}
                    </option>
                  ))}
                </select>
                <ChevronDown className="absolute right-3 top-1/2 -translate-y-1/2 w-4 h-4 text-[#C4B49A] pointer-events-none" />
              </div>
            </Field>

            <Field label="Paciente (opcional)">
              <div className="relative">
                <select
                  value={saleForm.patient_id}
                  onChange={e => setSaleForm(f => ({ ...f, patient_id: e.target.value }))}
                  className={inputCls + ' appearance-none pr-8'}
                >
                  <option value="">Sem paciente vinculado</option>
                  {patients.map(p => (
                    <option key={p.id} value={p.id}>{p.full_name || p.name}</option>
                  ))}
                </select>
                <ChevronDown className="absolute right-3 top-1/2 -translate-y-1/2 w-4 h-4 text-[#C4B49A] pointer-events-none" />
              </div>
            </Field>

            <Field label="Quantidade *">
              <input
                type="number"
                min="1"
                value={saleForm.quantity}
                onChange={e => setSaleForm(f => ({ ...f, quantity: e.target.value }))}
                className={inputCls}
              />
            </Field>

            {saleTotal > 0 && (
              <div className="p-4 rounded-xl bg-gradient-to-br from-[#F5EDE0] to-[#EDE0CC] border border-[#D4B48A]">
                <p className="text-xs text-[#7A5A2A] uppercase tracking-wide font-medium">Total da venda</p>
                <p className="text-2xl font-bold text-[#3D2E22] mt-1" style={{ fontFamily: 'Cormorant Garamond, serif' }}>
                  {fmtCurrency(saleTotal)}
                </p>
              </div>
            )}

            <Field label="Observações">
              <textarea
                value={saleForm.notes}
                onChange={e => setSaleForm(f => ({ ...f, notes: e.target.value }))}
                placeholder="Observações opcionais..."
                rows={2}
                className={inputCls + ' resize-none'}
              />
            </Field>

            {saleError && (
              <div className="flex items-center gap-2 p-3 rounded-xl bg-red-50 border border-red-100 text-sm text-red-600">
                <AlertCircle className="w-4 h-4 flex-shrink-0" /> {saleError}
              </div>
            )}

            <div className="flex gap-3 pt-2">
              <button
                onClick={() => setShowSaleModal(false)}
                className="flex-1 py-2.5 rounded-xl border border-[#E8D5B7] text-sm text-[#7A6A5A] hover:bg-[#FAF7F2] transition-colors"
              >
                Cancelar
              </button>
              <button
                onClick={saveSale}
                disabled={saleSaving}
                className="flex-1 py-2.5 rounded-xl bg-[#3D2E22] text-white text-sm font-medium hover:bg-[#4E3A2A] disabled:opacity-50 transition-colors"
              >
                {saleSaving ? 'Salvando...' : 'Confirmar Venda'}
              </button>
            </div>
          </div>
        </Modal>
      )}
    </div>
  );
}
