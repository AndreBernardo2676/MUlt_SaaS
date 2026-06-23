export type UserRole = 'admin' | 'professional' | 'receptionist';

export type AppointmentStatus = 'scheduled' | 'confirmed' | 'completed' | 'cancelled' | 'no_show';

export type MessageDirection = 'inbound' | 'outbound';

export type MessageStatus = 'pending' | 'sent' | 'delivered' | 'read' | 'failed';

export type ReminderType = '24h' | '1h' | 'confirmation' | 'custom';

export type ReminderStatus = 'pending' | 'sent' | 'failed' | 'cancelled';

export interface Clinic {
  id: string;
  name: string;
  phone: string;
  email: string;
  address: string;
  logo_url: string;
  plan: string;
  active: boolean;
  created_at: string;
  updated_at: string;
}

export interface Profile {
  id: string;
  clinic_id: string | null;
  full_name: string;
  email: string;
  phone: string;
  avatar_url: string;
  role: UserRole;
  active: boolean;
  created_at: string;
  updated_at: string;
}

export interface Patient {
  id: string;
  clinic_id: string;
  tenant_id?: string;
  full_name: string;
  name?: string;
  cpf: string;
  phone: string;
  whatsapp: string;
  email: string;
  birth_date: string | null;
  observations: string;
  photo_url: string;
  chat_status?: string;
  created_by: string | null;
  active: boolean;
  created_at: string;
  updated_at: string;
}

export interface Professional {
  id: string;
  clinic_id: string;
  profile_id: string | null;
  name: string;
  specialty: string;
  bio: string;
  avatar_url: string;
  color: string;
  active: boolean;
  created_at: string;
  updated_at: string;
}

export interface Service {
  id: string;
  clinic_id: string;
  tenant_id?: string;
  name: string;
  description?: string;
  duration_minutes: number;
  price: number;
  active: boolean;
  created_at: string;
  updated_at: string;
}

export interface Appointment {
  id: string;
  clinic_id: string;
  tenant_id?: string;
  patient_id: string;
  professional_id: string | null;
  service_id?: string | null;
  appointment_date: string;
  appointment_time: string;
  date?: string;
  time?: string;
  duration_minutes: number;
  service: string;
  status: AppointmentStatus;
  notes: string;
  created_by: string | null;
  created_at: string;
  updated_at: string;
  patient?: Patient;
  professional?: Professional;
}

export interface Message {
  id: string;
  clinic_id: string;
  patient_id: string | null;
  direction: MessageDirection;
  content: string;
  status: MessageStatus;
  whatsapp_message_id: string;
  phone_number: string;
  created_at: string;
  patient?: Patient;
}

export interface Reminder {
  id: string;
  appointment_id: string;
  clinic_id: string;
  type: ReminderType;
  message_template: string;
  scheduled_at: string;
  sent_at: string | null;
  status: ReminderStatus;
  created_at: string;
  appointment?: Appointment;
}

export interface ClinicSetting {
  id: string;
  clinic_id: string;
  key: string;
  value: string;
  created_at: string;
  updated_at: string;
}

export interface Product {
  id: string;
  clinic_id: string;
  name: string;
  description: string;
  price: number;
  stock: number;
  active: boolean;
  created_at: string;
  updated_at: string;
}

export interface ProductSale {
  id: string;
  clinic_id: string;
  patient_id: string | null;
  product_id: string;
  quantity: number;
  unit_price: number;
  total_price: number;
  sale_date: string;
  notes: string;
  created_by: string | null;
  created_at: string;
  patient?: Patient;
  product?: Product;
}

export interface DashboardStats {
  totalPatients: number;
  todayAppointments: number;
  confirmedAppointments: number;
  cancelledAppointments: number;
  monthlyAppointments: number;
  newPatientsThisMonth: number;
}
