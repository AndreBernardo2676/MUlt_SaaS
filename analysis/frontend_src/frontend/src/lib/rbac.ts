import { UserRole } from '@/types';

/**
 * Role hierarchy: admin > professional > receptionist
 * All checks are advisory on the frontend — the real enforcement is in the DB via RLS + triggers.
 * Never skip DB-level validation based on these helpers alone.
 */

const ROLE_HIERARCHY: Record<UserRole, number> = {
  admin: 3,
  professional: 2,
  receptionist: 1,
};

export function hasRole(userRole: UserRole | undefined, required: UserRole): boolean {
  if (!userRole) return false;
  return ROLE_HIERARCHY[userRole] >= ROLE_HIERARCHY[required];
}

export function isAdmin(role: UserRole | undefined): boolean {
  return role === 'admin';
}

export function canManagePatients(role: UserRole | undefined): boolean {
  return hasRole(role, 'receptionist');
}

export function canManageAppointments(role: UserRole | undefined): boolean {
  return hasRole(role, 'receptionist');
}

export function canManageProfessionals(role: UserRole | undefined): boolean {
  return isAdmin(role);
}

export function canManageSettings(role: UserRole | undefined): boolean {
  return isAdmin(role);
}

export function canDeleteRecords(role: UserRole | undefined): boolean {
  return isAdmin(role);
}

export function canViewMessages(role: UserRole | undefined): boolean {
  return hasRole(role, 'receptionist');
}
