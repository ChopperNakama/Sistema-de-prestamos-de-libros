export interface LoanRequest {
  idLibro: number;
  idLibros?: number[];
  fechaPrestamo: string;
  fechaLimite: string;
  tipoPrestamo?: string;
  delivery?: DeliveryRequest;
}

export interface LoanResponse {
  idPrestamo?: number;
  idReserva?: number;
  idLibro: number;
  idEjemplar: number;
  codigoBarras: string;
  titulo: string;
  fechaPrestamo: string;
  fechaLimite: string;
  estado: string;
  message: string;
}

export interface DeliveryRequest {
  direccion: string;
  referencia?: string;
  distrito: string;
  ciudad?: string;
  fechaEntrega?: string;
  turnoEntrega?: string;
  observaciones?: string;
}

export interface DeliveryResponse {
  idDelivery: number;
  idPrestamo: number;
  estado: string;
  message: string;
}

export interface ReturnRequest {
  idEjemplar?: number;
  fechaDevolucion?: string;
  estadoLibro: string;
  observacion?: string;
}

export interface ReturnResponse {
  idDevolucion: number;
  idPrestamo: number;
  fechaDevolucion: string;
  estadoLibro: string;
  multaGenerada: boolean;
  montoMulta?: number;
  motivoMulta?: string;
  message: string;
}

export interface LoanSummary {
  idPrestamo?: number;
  idReserva?: number;
  idLibro: number;
  idEjemplar: number;
  titulo: string;
  autor: string;
  codigoBarras: string;
  fechaPrestamo: string;
  fechaLimite: string;
  fechaDevolucion?: string;
  tipoPrestamo: string;
  estadoPrestamo: string;
  estadoReserva?: string;
  fechaExpiracion?: string;
  idDelivery?: number;
  estadoDelivery?: string;
  codigoEntrega?: string;
  estadoLibro?: string;
  grupoReserva?: string;
  montoDelivery?: number;
}

export interface NotificationItem {
  idNotificacion: number;
  mensaje: string;
  fecha?: string;
  tipo?: string;
  estado?: string;
}

export interface UsuarioResumen {
  idUsuario: number;
  numeroDocumento: string;
  nombre: string;
  apellido: string;
}

export interface PaymentRequest {
  tipo?: string;
  idReferencia?: number;
  numeroTarjeta: string;
  titular: string;
  fechaExpiracion: string;
  cvv: string;
}

export interface MercadoPagoPreferenceRequest {
  tipo: 'MULTA' | 'DELIVERY' | 'RESERVA_DELIVERY';
  idReferencia: number;
}

export interface MercadoPagoPreferenceResponse {
  preferenceId: string;
  initPoint: string;
  sandboxInitPoint?: string;
  externalReference: string;
  monto: number;
  mensaje: string;
}

export interface MercadoPagoConfirmRequest {
  externalReference?: string;
  paymentId?: string;
  status?: string;
  collectionStatus?: string;
}

export interface Fine {
  idMulta: number;
  idPrestamo: number;
  idUsuario: number;
  usuario: string;
  numeroDocumento: string;
  titulo: string;
  codigoBarras: string;
  fechaDevolucion?: string;
  monto: number;
  motivo: string;
  estado: string;
}
