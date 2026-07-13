export interface AdminStats {
  usuarios: number;
  empleados: number;
  repartidores: number;
  administradores: number;
  libros: number;
  librosDisponibles: number;
}

export interface AdminMonthlyAnalytics {
  periodo: string;
  prestamos: number;
  devoluciones: number;
  multas: number;
}

export interface AdminAnalytics {
  totalPrestamos: number;
  totalDevoluciones: number;
  totalMultas: number;
  montoMultasPendientes: number;
  montoMultasPagadas: number;
  mensual: AdminMonthlyAnalytics[];
}

export interface Empleado {
  numeroDocumento: string;
  firstname: string;
  lastname: string;
  documentType: string;
  email: string;
  phone?: string;
  cargo?: string;
  fechaRegistro?: string;
  password?: string;
}

export interface Repartidor {
  idRepartidor?: number;
  numeroDocumento: string;
  firstname: string;
  lastname: string;
  documentType: string;
  email: string;
  phone?: string;
  fechaRegistro?: string;
  password?: string;
}


